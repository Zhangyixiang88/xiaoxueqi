package com.eduresource.service;

import com.eduresource.model.entity.UserProfile;
import com.eduresource.model.vo.UserProfileVO;
import com.eduresource.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserProfileRepository userProfileRepository;

    /**
     * Get existing profile or create a default one.
     */
    @Transactional
    public UserProfileVO getOrCreateProfile(Long userId) {
        Optional<UserProfile> existing = userProfileRepository.findByUserId(userId);

        UserProfile profile;
        if (existing.isPresent()) {
            profile = existing.get();
            log.debug("Found existing profile for user {}", userId);
        } else {
            profile = UserProfile.builder()
                    .userId(userId)
                    .interestTags("{}")
                    .subjectPreference("{}")
                    .activityScore(0)
                    .build();
            profile = userProfileRepository.save(profile);
            log.info("Created default profile for user {}", userId);
        }

        return mapToVO(profile);
    }

    /**
     * Update profile fields.
     */
    @Transactional
    public void updateProfile(Long userId, String interestTags, String subjectPreference, Integer activityScore) {
        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElse(UserProfile.builder()
                        .userId(userId)
                        .interestTags("{}")
                        .subjectPreference("{}")
                        .activityScore(0)
                        .build());

        if (interestTags != null) {
            profile.setInterestTags(interestTags);
        }
        if (subjectPreference != null) {
            profile.setSubjectPreference(subjectPreference);
        }
        if (activityScore != null) {
            profile.setActivityScore(activityScore);
        }

        userProfileRepository.save(profile);
        log.info("User profile updated for userId={}", userId);
    }

    // ==================== Helper ====================

    private UserProfileVO mapToVO(UserProfile profile) {
        return UserProfileVO.builder()
                .userId(profile.getUserId())
                .interestTags(profile.getInterestTags())
                .subjectPreference(profile.getSubjectPreference())
                .activityScore(profile.getActivityScore())
                .build();
    }
}
