package com.eduresource;

import com.eduresource.exception.BusinessException;
import com.eduresource.model.dto.ForgotPasswordRequest;
import com.eduresource.model.dto.LoginRequest;
import com.eduresource.model.dto.RegisterRequest;
import com.eduresource.model.dto.ResetPasswordRequest;
import com.eduresource.model.entity.PasswordResetToken;
import com.eduresource.model.entity.SysUser;
import com.eduresource.model.enums.UserRole;
import com.eduresource.model.vo.LoginVO;
import com.eduresource.repository.PasswordResetTokenRepository;
import com.eduresource.repository.SysUserRepository;
import com.eduresource.security.JwtTokenProvider;
import com.eduresource.security.SecurityUtils;
import com.eduresource.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Unit Tests")
class AuthServiceTest {

    @Mock
    private SysUserRepository sysUserRepository;
    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtTokenProvider jwtTokenProvider;
    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "tokenExpirationMs", 3600000L);
        ReflectionTestUtils.setField(authService, "resetSecretKey", "TestPasswordResetSecretKey");
    }

    // ---- Login Tests ----

    @Test
    @DisplayName("login should succeed with correct credentials")
    void testLoginSuccess() {
        LoginRequest request = new LoginRequest("testuser", "Password1!");
        SysUser user = SysUser.builder()
                .id(1L).username("testuser").password("encodedPassword")
                .nickname("Tester").role(UserRole.STUDENT).avatar("avatar.png")
                .enabled(true).build();

        when(sysUserRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Password1!", "encodedPassword")).thenReturn(true);
        when(jwtTokenProvider.generateToken(1L, "testuser", "STUDENT")).thenReturn("jwt-token-123");

        LoginVO result = authService.login(request);

        assertNotNull(result);
        assertNotNull(result.getToken());
        assertEquals("jwt-token-123", result.getToken());
        assertEquals(1L, result.getUserId());
        assertEquals("testuser", result.getUsername());
        assertEquals("Tester", result.getNickname());
        assertEquals("STUDENT", result.getRole());
        assertEquals("avatar.png", result.getAvatar());

        verify(jwtTokenProvider).generateToken(1L, "testuser", "STUDENT");
    }

    @Test
    @DisplayName("login should throw BusinessException(2001) when password is wrong")
    void testLoginFailedWrongPassword() {
        LoginRequest request = new LoginRequest("testuser", "WrongPassword1!");
        SysUser user = SysUser.builder()
                .id(1L).username("testuser").password("encodedPassword")
                .enabled(true).role(UserRole.STUDENT).build();

        when(sysUserRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPassword1!", "encodedPassword")).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.login(request));
        assertEquals(2001, ex.getCode());

        verify(jwtTokenProvider, never()).generateToken(anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("login should throw BusinessException(2001) when user not found")
    void testLoginFailedUserNotFound() {
        LoginRequest request = new LoginRequest("nonexistent", "Password1!");

        when(sysUserRepository.findByUsername("nonexistent")).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.login(request));
        assertEquals(2001, ex.getCode());
    }

    // ---- Register Tests ----

    @Test
    @DisplayName("register should succeed and return LoginVO with token")
    void testRegisterSuccess() {
        RegisterRequest request = RegisterRequest.builder()
                .username("newuser").password("Password1!")
                .nickname("NewUser").email("new@example.com")
                .role("STUDENT").build();

        when(sysUserRepository.existsByUsername("newuser")).thenReturn(false);
        when(sysUserRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password1!")).thenReturn("encodedPassword");
        when(jwtTokenProvider.generateToken(anyLong(), eq("newuser"), eq("STUDENT")))
                .thenReturn("jwt-token-new");

        SysUser savedUser = SysUser.builder()
                .id(10L).username("newuser").password("encodedPassword")
                .nickname("NewUser").email("new@example.com")
                .role(UserRole.STUDENT).enabled(true).build();
        when(sysUserRepository.save(any(SysUser.class))).thenReturn(savedUser);

        LoginVO result = authService.register(request);

        assertNotNull(result);
        assertEquals("jwt-token-new", result.getToken());
        assertEquals(10L, result.getUserId());
        assertEquals("newuser", result.getUsername());

        verify(sysUserRepository).save(any(SysUser.class));
    }

    @Test
    @DisplayName("register should throw BusinessException(1001) when username already exists")
    void testRegisterUsernameExists() {
        RegisterRequest request = RegisterRequest.builder()
                .username("existing").password("Password1!")
                .email("new@example.com").role("STUDENT").build();

        when(sysUserRepository.existsByUsername("existing")).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.register(request));
        assertEquals(1001, ex.getCode());

        verify(sysUserRepository, never()).save(any());
    }

    @Nested
    @DisplayName("Password strength validation")
    class PasswordStrengthTests {

        @ParameterizedTest
        @ValueSource(strings = {"short", "abc", "1234567"})
        @DisplayName("should reject too short passwords")
        void testRegisterPasswordTooShort(String weakPassword) {
            RegisterRequest request = RegisterRequest.builder()
                    .username("user1").password(weakPassword)
                    .email("user1@example.com").role("STUDENT").build();

            when(sysUserRepository.existsByUsername("user1")).thenReturn(false);
            when(sysUserRepository.existsByEmail("user1@example.com")).thenReturn(false);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> authService.register(request));
            assertEquals(4001, ex.getCode());
        }

        @ParameterizedTest
        @ValueSource(strings = {"alllowercase1!", "password123!"})
        @DisplayName("should reject passwords without uppercase")
        void testRegisterPasswordNoUppercase(String weakPassword) {
            RegisterRequest request = RegisterRequest.builder()
                    .username("user2").password(weakPassword)
                    .email("user2@example.com").role("STUDENT").build();

            when(sysUserRepository.existsByUsername("user2")).thenReturn(false);
            when(sysUserRepository.existsByEmail("user2@example.com")).thenReturn(false);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> authService.register(request));
            assertEquals(4001, ex.getCode());
        }

        @ParameterizedTest
        @ValueSource(strings = {"ALLUPPER1!", "PASSWORD123!"})
        @DisplayName("should reject passwords without lowercase")
        void testRegisterPasswordNoLowercase(String weakPassword) {
            RegisterRequest request = RegisterRequest.builder()
                    .username("user3").password(weakPassword)
                    .email("user3@example.com").role("STUDENT").build();

            when(sysUserRepository.existsByUsername("user3")).thenReturn(false);
            when(sysUserRepository.existsByEmail("user3@example.com")).thenReturn(false);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> authService.register(request));
            assertEquals(4001, ex.getCode());
        }

        @ParameterizedTest
        @ValueSource(strings = {"NoDigits!", "AbcDefgh!"})
        @DisplayName("should reject passwords without digit")
        void testRegisterPasswordNoDigit(String weakPassword) {
            RegisterRequest request = RegisterRequest.builder()
                    .username("user4").password(weakPassword)
                    .email("user4@example.com").role("STUDENT").build();

            when(sysUserRepository.existsByUsername("user4")).thenReturn(false);
            when(sysUserRepository.existsByEmail("user4@example.com")).thenReturn(false);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> authService.register(request));
            assertEquals(4001, ex.getCode());
        }
    }

    // ---- Forgot Password Tests ----

    @Test
    @DisplayName("forgotPassword should create token when email exists")
    void testForgotPasswordEmailExists() {
        ForgotPasswordRequest request = new ForgotPasswordRequest("user@example.com");
        SysUser user = SysUser.builder().id(1L).username("user")
                .email("user@example.com").password("encoded").build();

        when(sysUserRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordResetTokenRepository.save(any(PasswordResetToken.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        assertDoesNotThrow(() -> authService.forgotPassword(request));

        ArgumentCaptor<PasswordResetToken> tokenCaptor =
                ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(passwordResetTokenRepository).save(tokenCaptor.capture());
        PasswordResetToken saved = tokenCaptor.getValue();
        assertEquals(1L, saved.getUserId());
        assertFalse(saved.getUsed());
        assertNotNull(saved.getTokenHash());
        assertNotNull(saved.getExpiresAt());
    }

    @Test
    @DisplayName("forgotPassword should not throw when email does not exist")
    void testForgotPasswordEmailNotFound() {
        ForgotPasswordRequest request = new ForgotPasswordRequest("nonexistent@example.com");

        when(sysUserRepository.findByEmail("nonexistent@example.com"))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(() -> authService.forgotPassword(request));

        verify(passwordResetTokenRepository, never()).save(any());
    }

    // ---- Reset Password Tests ----

    @Test
    @DisplayName("resetPassword should update password and mark token used")
    void testResetPasswordSuccess() {
        String rawToken = "valid-reset-token";
        ResetPasswordRequest request = ResetPasswordRequest.builder()
                .token(rawToken).newPassword("NewPassword1!")
                .csrfToken("csrf123").build();

        SysUser user = SysUser.builder()
                .id(1L).username("user").password("oldPassword")
                .email("user@example.com").role(UserRole.STUDENT).enabled(true).build();

        PasswordResetToken resetToken = PasswordResetToken.builder()
                .id(1L).userId(1L)
                .tokenHash("expected-hash")
                .used(false)
                .expiresAt(LocalDateTime.now().plusHours(1))
                .createdAt(LocalDateTime.now()).build();

        // We can't mock the private hashToken method, so we need a different approach.
        // We'll mock findByTokenHash to return the token — it matches any string
        // because hashToken generates the same hash given the same input + same secret key.
        // Let's verify via ArgumentCaptor that save is called correctly.

        when(passwordResetTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(resetToken));
        when(sysUserRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("NewPassword1!")).thenReturn("encodedNewPassword");
        when(sysUserRepository.save(any(SysUser.class))).thenReturn(user);
        when(passwordResetTokenRepository.save(any(PasswordResetToken.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        assertDoesNotThrow(() -> authService.resetPassword(request));

        verify(passwordEncoder).encode("NewPassword1!");
        verify(sysUserRepository).save(user);
        assertEquals("encodedNewPassword", user.getPassword());

        ArgumentCaptor<PasswordResetToken> tokenCaptor =
                ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(passwordResetTokenRepository, atLeast(1)).save(tokenCaptor.capture());
        PasswordResetToken savedToken = tokenCaptor.getAllValues().stream()
                .filter(t -> t.getUsed() != null && t.getUsed())
                .findFirst().orElse(null);
        assertNotNull(savedToken);
        assertTrue(savedToken.getUsed());
    }
}
