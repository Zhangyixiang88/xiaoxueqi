package com.eduresource;

import com.eduresource.model.dto.LoginRequest;
import com.eduresource.model.dto.RegisterRequest;
import com.eduresource.security.JwtTokenProvider;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Auth Integration Tests — Full Auth Flow")
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private static String userToken;
    private static final String TEST_USERNAME = "integrationuser";
    private static final String TEST_PASSWORD = "Integration1!";
    private static final String TEST_EMAIL = "integration@example.com";

    @Test
    @Order(1)
    @DisplayName("Complete register → login → me flow")
    void testRegisterAndLogin() throws Exception {
        // 1. Register
        RegisterRequest registerRequest = RegisterRequest.builder()
                .username(TEST_USERNAME)
                .password(TEST_PASSWORD)
                .nickname("Integration Tester")
                .email(TEST_EMAIL)
                .role("STUDENT")
                .build();

        MvcResult registerResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.token").isString())
                .andExpect(jsonPath("$.data.username").value(TEST_USERNAME))
                .andExpect(jsonPath("$.data.userId").isNumber())
                .andReturn();

        String registerResponse = registerResult.getResponse().getContentAsString();
        JsonNode registerJson = objectMapper.readTree(registerResponse);
        String registerToken = registerJson.get("data").get("token").asText();
        assertNotNull(registerToken);
        assertTrue(jwtTokenProvider.validateToken(registerToken));

        // 2. Login
        LoginRequest loginRequest = new LoginRequest(TEST_USERNAME, TEST_PASSWORD);
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.token").isString())
                .andExpect(jsonPath("$.data.username").value(TEST_USERNAME))
                .andExpect(jsonPath("$.data.userId").isNumber())
                .andReturn();

        String loginResponse = loginResult.getResponse().getContentAsString();
        JsonNode loginJson = objectMapper.readTree(loginResponse);
        userToken = loginJson.get("data").get("token").asText();
        assertNotNull(userToken);
        assertTrue(jwtTokenProvider.validateToken(userToken));

        // 3. GET /api/auth/me with token
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value(TEST_USERNAME))
                .andExpect(jsonPath("$.data.email").value(TEST_EMAIL))
                .andExpect(jsonPath("$.data.nickname").value("Integration Tester"))
                .andExpect(jsonPath("$.data.role").value("STUDENT"))
                .andExpect(jsonPath("$.data.id").exists());
    }

    @Test
    @Order(2)
    @DisplayName("Access /api/auth/me without token should return 401/403")
    void testUnauthorizedAccess() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @Order(3)
    @DisplayName("Login with wrong password should fail")
    void testLoginWithWrongPassword() throws Exception {
        LoginRequest loginRequest = new LoginRequest(TEST_USERNAME, "WrongPassword1!");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.code").value(2001));
    }

    @Test
    @Order(4)
    @DisplayName("Login with non-existent user should fail")
    void testLoginWithNonExistentUser() throws Exception {
        LoginRequest loginRequest = new LoginRequest("nonexistent_user", "Password1!");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.code").value(2001));
    }

    @Test
    @Order(5)
    @DisplayName("Register with duplicate username should fail")
    void testRegisterDuplicateUsername() throws Exception {
        RegisterRequest registerRequest = RegisterRequest.builder()
                .username(TEST_USERNAME)
                .password("AnotherPass1!")
                .email("another@example.com")
                .role("STUDENT")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.code").value(1001));
    }

    @Test
    @Order(6)
    @DisplayName("Register with weak password should fail with code 4001")
    void testRegisterWeakPassword() throws Exception {
        // Password passes bean validation (@Size(min=8)) but fails business logic
        // (all lowercase, no uppercase, no digit, no special char)
        RegisterRequest registerRequest = RegisterRequest.builder()
                .username("weakuser")
                .password("onlylowercase")
                .email("weak@example.com")
                .role("STUDENT")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.code").value(4001));
    }

    @Test
    @Order(7)
    @DisplayName("Forgot password should not throw for any email")
    void testForgotPassword() throws Exception {
        String json = "{\"email\":\"" + TEST_EMAIL + "\"}";

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(8)
    @DisplayName("Access protected endpoint without token should return 401/403")
    void testProtectedEndpointWithoutToken() throws Exception {
        mockMvc.perform(post("/api/resources/1/submit"))
                .andExpect(status().is4xxClientError());
    }
}
