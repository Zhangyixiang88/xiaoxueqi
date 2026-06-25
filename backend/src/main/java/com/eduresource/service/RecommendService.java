package com.eduresource.service;

import com.eduresource.model.entity.LikeRecord;
import com.eduresource.model.entity.Resource;
import com.eduresource.model.entity.ResourceTag;
import com.eduresource.model.entity.SysCategory;
import com.eduresource.model.entity.SysTag;
import com.eduresource.model.entity.SysUser;
import com.eduresource.model.entity.UserProfile;
import com.eduresource.model.entity.Work;
import com.eduresource.model.entity.WorkTag;
import com.eduresource.model.enums.CommentTargetType;
import com.eduresource.model.enums.ResourceStatus;
import com.eduresource.model.vo.ResourceVO;
import com.eduresource.model.vo.TagVO;
import com.eduresource.model.vo.WorkVO;
import com.eduresource.repository.LikeRecordRepository;
import com.eduresource.repository.ResourceRepository;
import com.eduresource.repository.ResourceTagRepository;
import com.eduresource.repository.SysCategoryRepository;
import com.eduresource.repository.SysTagRepository;
import com.eduresource.repository.SysUserRepository;
import com.eduresource.repository.UserProfileRepository;
import com.eduresource.repository.WorkRepository;
import com.eduresource.repository.WorkTagRepository;
import com.eduresource.security.SecurityUtils;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendService {

    private final ResourceRepository resourceRepository;
    private final WorkRepository workRepository;
    private final UserProfileRepository userProfileRepository;
    private final LikeRecordRepository likeRecordRepository;
    private final SysTagRepository sysTagRepository;
    private final ResourceTagRepository resourceTagRepository;
    private final WorkTagRepository workTagRepository;
    private final SysCategoryRepository sysCategoryRepository;
    private final SysUserRepository sysUserRepository;
    private final SecurityUtils securityUtils;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Get recommended resources for the current user.
     * If authenticated and has interest tags, recommend by tags.
     * Otherwise return most viewed resources.
     */
    public List<ResourceVO> getRecommendations(int limit) {
        Long userId = securityUtils.getCurrentUserId();

        if (userId != null) {
            Optional<UserProfile> profileOpt = userProfileRepository.findByUserId(userId);
            if (profileOpt.isPresent()) {
                UserProfile profile = profileOpt.get();
                try {
                    Map<String, Integer> tagWeights = objectMapper.readValue(
                            profile.getInterestTags(),
                            new TypeReference<Map<String, Integer>>() {}
                    );
                    if (tagWeights != null && !tagWeights.isEmpty()) {
                        return recommendByTags(tagWeights, limit);
                    }
                } catch (Exception e) {
                    log.debug("Failed to parse interest tags for user {}, falling back to popular: {}",
                            userId, e.getMessage());
                }
            }
        }

        // Fallback: most viewed resources
        return getPopularResources(limit);
    }

    /**
     * Get recommended works for the current user.
     */
    public List<WorkVO> getRecommendedWorks(int limit) {
        Long userId = securityUtils.getCurrentUserId();

        if (userId != null) {
            Optional<UserProfile> profileOpt = userProfileRepository.findByUserId(userId);
            if (profileOpt.isPresent()) {
                UserProfile profile = profileOpt.get();
                try {
                    Map<String, Integer> tagWeights = objectMapper.readValue(
                            profile.getInterestTags(),
                            new TypeReference<Map<String, Integer>>() {}
                    );
                    if (tagWeights != null && !tagWeights.isEmpty()) {
                        return recommendWorksByTags(tagWeights, limit);
                    }
                } catch (Exception e) {
                    log.debug("Failed to parse interest tags for user {}, falling back to popular works: {}",
                            userId, e.getMessage());
                }
            }
        }

        // Fallback: most viewed works
        return getPopularWorks(limit);
    }

    /**
     * Update user profile based on their view and like history.
     */
    @Transactional
    public void updateUserProfile(Long userId) {
        if (userId == null) {
            return;
        }

        // Analyze user's liked items to build tag/category preferences
        Map<Long, Integer> tagScore = new HashMap<>();
        Map<Long, Integer> categoryScore = new HashMap<>();
        int totalInteractions = 0;

        // Process liked resources and works
        List<LikeRecord> likedResources = getLikedRecords(userId);
        for (LikeRecord like : likedResources) {
            if (like.getTargetType() == CommentTargetType.RESOURCE) {
                processResourceTags(like.getTargetId(), tagScore, categoryScore);
                totalInteractions++;
            } else if (like.getTargetType() == CommentTargetType.WORK) {
                processWorkTags(like.getTargetId(), tagScore, categoryScore);
                totalInteractions++;
            }
        }

        // Build interest_tags JSON: {tagId: weight}
        Map<String, Integer> tagWeights = new HashMap<>();
        if (!tagScore.isEmpty()) {
            int maxTagScore = tagScore.values().stream().max(Integer::compareTo).orElse(1);
            for (Map.Entry<Long, Integer> entry : tagScore.entrySet()) {
                int weight = Math.min(100, (int) Math.round(
                        (double) entry.getValue() / maxTagScore * 100));
                tagWeights.put(String.valueOf(entry.getKey()), weight);
            }
        }

        // Build subject_preference JSON: {categoryId: count}
        Map<String, Integer> subjectPref = new HashMap<>();
        for (Map.Entry<Long, Integer> entry : categoryScore.entrySet()) {
            subjectPref.put(String.valueOf(entry.getKey()), entry.getValue());
        }

        // Calculate activity_score (0-100)
        int activityScore = Math.min(100, totalInteractions * 10);

        // Save
        try {
            String interestTagsJson = tagWeights.isEmpty() ? "{}" : objectMapper.writeValueAsString(tagWeights);
            String subjectPrefJson = subjectPref.isEmpty() ? "{}" : objectMapper.writeValueAsString(subjectPref);

            UserProfile profile = userProfileRepository.findByUserId(userId)
                    .orElse(UserProfile.builder()
                            .userId(userId)
                            .interestTags("{}")
                            .subjectPreference("{}")
                            .activityScore(0)
                            .build());

            profile.setInterestTags(interestTagsJson);
            profile.setSubjectPreference(subjectPrefJson);
            profile.setActivityScore(activityScore);
            userProfileRepository.save(profile);

            log.info("User profile updated for userId={}, activityScore={}", userId, activityScore);
        } catch (Exception e) {
            log.error("Failed to update user profile for userId={}: {}", userId, e.getMessage());
        }
    }

    /**
     * Find resources with similar tags (same category + overlapping tags), exclude self.
     */
    public List<ResourceVO> getSimilarResources(Long resourceId, int limit) {
        Resource resource = resourceRepository.findById(resourceId).orElse(null);
        if (resource == null) {
            return Collections.emptyList();
        }

        Set<Long> resourceTagIds = resourceTagRepository.findByResourceId(resourceId).stream()
                .map(ResourceTag::getTagId)
                .collect(Collectors.toSet());

        if (resourceTagIds.isEmpty()) {
            return Collections.emptyList();
        }

        // Find resources sharing tags
        List<ResourceTag> relatedTags = resourceTagRepository.findByTagIdIn(
                new ArrayList<>(resourceTagIds));
        Set<Long> relatedResourceIds = relatedTags.stream()
                .map(ResourceTag::getResourceId)
                .filter(id -> !id.equals(resourceId))
                .collect(Collectors.toSet());

        // Load resources, filter published
        List<Resource> similarResources = new ArrayList<>();
        for (Long rid : relatedResourceIds) {
            resourceRepository.findById(rid).ifPresent(r -> {
                if (r.getStatus() == ResourceStatus.PUBLISHED) {
                    similarResources.add(r);
                }
            });
        }

        // Sort by overlapping tag count descending, then by viewCount
        similarResources.sort((a, b) -> {
            Set<Long> aTags = resourceTagRepository.findByResourceId(a.getId()).stream()
                    .map(ResourceTag::getTagId)
                    .collect(Collectors.toSet());
            Set<Long> bTags = resourceTagRepository.findByResourceId(b.getId()).stream()
                    .map(ResourceTag::getTagId)
                    .collect(Collectors.toSet());

            long aOverlap = aTags.stream().filter(resourceTagIds::contains).count();
            long bOverlap = bTags.stream().filter(resourceTagIds::contains).count();

            int tagCompare = Long.compare(bOverlap, aOverlap);
            if (tagCompare != 0) return tagCompare;

            // Same category bonus
            boolean aSameCat = resource.getCategoryId() != null
                    && resource.getCategoryId().equals(a.getCategoryId());
            boolean bSameCat = resource.getCategoryId() != null
                    && resource.getCategoryId().equals(b.getCategoryId());

            if (aSameCat && !bSameCat) return -1;
            if (!aSameCat && bSameCat) return 1;

            return Long.compare(b.getViewCount(), a.getViewCount());
        });

        return similarResources.stream()
                .limit(limit)
                .map(this::mapResourceToVO)
                .collect(Collectors.toList());
    }

    // ==================== Private Methods ====================

    private List<ResourceVO> recommendByTags(Map<String, Integer> tagWeights, int limit) {
        Set<Long> preferredTagIds = tagWeights.keySet().stream()
                .map(key -> {
                    try { return Long.parseLong(key); } catch (NumberFormatException e) { return null; }
                })
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        if (preferredTagIds.isEmpty()) {
            return getPopularResources(limit);
        }

        List<ResourceTag> matchingTags = resourceTagRepository.findByTagIdIn(
                new ArrayList<>(preferredTagIds));
        Set<Long> candidateIds = matchingTags.stream()
                .map(ResourceTag::getResourceId)
                .collect(Collectors.toSet());

        List<Resource> candidates = new ArrayList<>();
        for (Long id : candidateIds) {
            resourceRepository.findById(id).ifPresent(r -> {
                if (r.getStatus() == ResourceStatus.PUBLISHED) {
                    candidates.add(r);
                }
            });
        }

        candidates.sort((a, b) -> {
            Set<Long> aTags = resourceTagRepository.findByResourceId(a.getId()).stream()
                    .map(ResourceTag::getTagId).collect(Collectors.toSet());
            Set<Long> bTags = resourceTagRepository.findByResourceId(b.getId()).stream()
                    .map(ResourceTag::getTagId).collect(Collectors.toSet());

            int aWeight = aTags.stream()
                    .mapToInt(t -> tagWeights.getOrDefault(String.valueOf(t), 0)).sum();
            int bWeight = bTags.stream()
                    .mapToInt(t -> tagWeights.getOrDefault(String.valueOf(t), 0)).sum();

            int weightCompare = Integer.compare(bWeight, aWeight);
            if (weightCompare != 0) return weightCompare;
            return Long.compare(b.getViewCount(), a.getViewCount());
        });

        return candidates.stream().limit(limit).map(this::mapResourceToVO).collect(Collectors.toList());
    }

    private List<WorkVO> recommendWorksByTags(Map<String, Integer> tagWeights, int limit) {
        Set<Long> preferredTagIds = tagWeights.keySet().stream()
                .map(key -> {
                    try { return Long.parseLong(key); } catch (NumberFormatException e) { return null; }
                })
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        if (preferredTagIds.isEmpty()) {
            return getPopularWorks(limit);
        }

        List<WorkTag> matchingTags = workTagRepository.findByTagIdIn(
                new ArrayList<>(preferredTagIds));
        Set<Long> candidateIds = matchingTags.stream()
                .map(WorkTag::getWorkId)
                .collect(Collectors.toSet());

        List<Work> candidates = new ArrayList<>();
        for (Long id : candidateIds) {
            workRepository.findById(id).ifPresent(w -> {
                if (w.getStatus() == ResourceStatus.PUBLISHED) {
                    candidates.add(w);
                }
            });
        }

        candidates.sort((a, b) -> {
            Set<Long> aTags = workTagRepository.findByWorkId(a.getId()).stream()
                    .map(WorkTag::getTagId).collect(Collectors.toSet());
            Set<Long> bTags = workTagRepository.findByWorkId(b.getId()).stream()
                    .map(WorkTag::getTagId).collect(Collectors.toSet());

            int aWeight = aTags.stream()
                    .mapToInt(t -> tagWeights.getOrDefault(String.valueOf(t), 0)).sum();
            int bWeight = bTags.stream()
                    .mapToInt(t -> tagWeights.getOrDefault(String.valueOf(t), 0)).sum();

            int weightCompare = Integer.compare(bWeight, aWeight);
            if (weightCompare != 0) return weightCompare;
            return Long.compare(b.getViewCount(), a.getViewCount());
        });

        return candidates.stream().limit(limit).map(this::mapWorkToVO).collect(Collectors.toList());
    }

    private List<ResourceVO> getPopularResources(int limit) {
        return resourceRepository.findTopByViewCount(PageRequest.of(0, limit))
                .stream().map(this::mapResourceToVO).collect(Collectors.toList());
    }

    private List<WorkVO> getPopularWorks(int limit) {
        return workRepository.findTopByViewCount(PageRequest.of(0, limit))
                .stream().map(this::mapWorkToVO).collect(Collectors.toList());
    }

    private void processResourceTags(Long resourceId, Map<Long, Integer> tagScore,
                                      Map<Long, Integer> categoryScore) {
        Resource resource = resourceRepository.findById(resourceId).orElse(null);
        if (resource == null) return;
        if (resource.getCategoryId() != null) {
            categoryScore.merge(resource.getCategoryId(), 1, Integer::sum);
        }
        resourceTagRepository.findByResourceId(resourceId)
                .forEach(rt -> tagScore.merge(rt.getTagId(), 1, Integer::sum));
    }

    private void processWorkTags(Long workId, Map<Long, Integer> tagScore,
                                  Map<Long, Integer> categoryScore) {
        Work work = workRepository.findById(workId).orElse(null);
        if (work == null) return;
        if (work.getCategoryId() != null) {
            categoryScore.merge(work.getCategoryId(), 1, Integer::sum);
        }
        workTagRepository.findByWorkId(workId)
                .forEach(wt -> tagScore.merge(wt.getTagId(), 1, Integer::sum));
    }

    private List<LikeRecord> getLikedRecords(Long userId) {
        List<LikeRecord> results = new ArrayList<>();
        results.addAll(likeRecordRepository.findByUserIdAndTargetType(userId, CommentTargetType.RESOURCE));
        results.addAll(likeRecordRepository.findByUserIdAndTargetType(userId, CommentTargetType.WORK));
        return results;
    }

    // ==================== Mapping ====================

    ResourceVO mapResourceToVO(Resource resource) {
        String categoryName = null;
        if (resource.getCategoryId() != null) {
            categoryName = sysCategoryRepository.findById(resource.getCategoryId())
                    .map(SysCategory::getName).orElse(null);
        }

        String uploaderName = sysUserRepository.findById(resource.getUploaderId())
                .map(SysUser::getNickname).orElse(null);

        List<TagVO> tags = resourceTagRepository.findByResourceId(resource.getId()).stream()
                .map(rt -> sysTagRepository.findById(rt.getTagId())
                        .map(tag -> TagVO.builder()
                                .id(tag.getId())
                                .name(tag.getName())
                                .majorCategory(tag.getMajorCategory().name())
                                .build())
                        .orElse(null))
                .filter(t -> t != null)
                .collect(Collectors.toList());

        return ResourceVO.builder()
                .id(resource.getId())
                .title(resource.getTitle())
                .description(resource.getDescription())
                .filePath(resource.getFilePath())
                .fileSize(resource.getFileSize())
                .fileType(resource.getFileType())
                .coverUrl(resource.getCoverUrl())
                .categoryId(resource.getCategoryId())
                .categoryName(categoryName)
                .uploaderId(resource.getUploaderId())
                .uploaderName(uploaderName)
                .status(resource.getStatus().name())
                .rejectReason(resource.getRejectReason())
                .version(resource.getVersion())
                .viewCount(resource.getViewCount())
                .likeCount(resource.getLikeCount())
                .commentCount(resource.getCommentCount())
                .downloadCount(resource.getDownloadCount())
                .tags(tags)
                .submittedAt(resource.getSubmittedAt())
                .reviewedAt(resource.getReviewedAt())
                .publishedAt(resource.getPublishedAt())
                .createdAt(resource.getCreatedAt())
                .updatedAt(resource.getUpdatedAt())
                .build();
    }

    private WorkVO mapWorkToVO(Work work) {
        String categoryName = null;
        if (work.getCategoryId() != null) {
            categoryName = sysCategoryRepository.findById(work.getCategoryId())
                    .map(SysCategory::getName).orElse(null);
        }

        String uploaderName = sysUserRepository.findById(work.getUploaderId())
                .map(SysUser::getNickname).orElse(null);

        List<TagVO> tags = workTagRepository.findByWorkId(work.getId()).stream()
                .map(wt -> sysTagRepository.findById(wt.getTagId())
                        .map(tag -> TagVO.builder()
                                .id(tag.getId())
                                .name(tag.getName())
                                .majorCategory(tag.getMajorCategory().name())
                                .build())
                        .orElse(null))
                .filter(t -> t != null)
                .collect(Collectors.toList());

        return WorkVO.builder()
                .id(work.getId())
                .title(work.getTitle())
                .description(work.getDescription())
                .coverUrl(work.getCoverUrl())
                .categoryId(work.getCategoryId())
                .categoryName(categoryName)
                .uploaderId(work.getUploaderId())
                .uploaderName(uploaderName)
                .workType(work.getWorkType().name())
                .status(work.getStatus().name())
                .rejectReason(work.getRejectReason())
                .version(work.getVersion())
                .viewCount(work.getViewCount())
                .likeCount(work.getLikeCount())
                .commentCount(work.getCommentCount())
                .files(Collections.emptyList())
                .tags(tags)
                .submittedAt(work.getSubmittedAt())
                .reviewedAt(work.getReviewedAt())
                .publishedAt(work.getPublishedAt())
                .createdAt(work.getCreatedAt())
                .updatedAt(work.getUpdatedAt())
                .build();
    }
}
