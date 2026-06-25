package com.eduresource.service;

import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import com.eduresource.model.entity.SysUser;
import com.eduresource.model.entity.UserProfile;
import com.eduresource.model.enums.UserRole;
import com.eduresource.model.vo.UserProfileVO;
import com.eduresource.model.vo.UserVO;
import com.eduresource.repository.SysUserRepository;
import com.eduresource.repository.UserProfileRepository;
import com.eduresource.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final SysUserRepository sysUserRepository;
    private final UserProfileRepository userProfileRepository;
    private final SecurityUtils securityUtils;

    @Transactional
    public UserVO updateNickname(Long userId, String nickname) {
        SysUser user = sysUserRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        user.setNickname(nickname);
        user.setUpdatedAt(LocalDateTime.now());
        sysUserRepository.save(user);

        return toUserVO(user);
    }

    @Transactional
    public UserVO updateAvatar(Long userId, String avatar) {
        SysUser user = sysUserRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        user.setAvatar(avatar);
        user.setUpdatedAt(LocalDateTime.now());
        sysUserRepository.save(user);

        return toUserVO(user);
    }

    public Map<String, Object> getUserProfile(Long userId) {
        SysUser user = sysUserRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);

        UserVO userVO = toUserVO(user);

        UserProfileVO profileVO = null;
        if (profile != null) {
            profileVO = UserProfileVO.builder()
                    .userId(profile.getUserId())
                    .interestTags(profile.getInterestTags())
                    .subjectPreference(profile.getSubjectPreference())
                    .activityScore(profile.getActivityScore())
                    .build();
        }

        Map<String, Object> result = new HashMap<>();
        result.put("user", userVO);
        result.put("profile", profileVO);
        return result;
    }

    public SysUser getUserById(Long userId) {
        return sysUserRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    @Transactional
    public UserVO updateUserRole(Long userId, String role) {
        Long currentUserId = securityUtils.getCurrentUserId();
        SysUser currentUser = sysUserRepository.findById(currentUserId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        if (currentUser.getRole() != UserRole.ADMIN) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        SysUser user = sysUserRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        UserRole newRole;
        try {
            newRole = UserRole.valueOf(role.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL);
        }

        user.setRole(newRole);
        user.setUpdatedAt(LocalDateTime.now());
        sysUserRepository.save(user);

        return toUserVO(user);
    }

    private UserVO toUserVO(SysUser user) {
        return UserVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .email(user.getEmail())
                .role(user.getRole().name())
                .avatar(user.getAvatar())
                .enabled(user.getEnabled())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
