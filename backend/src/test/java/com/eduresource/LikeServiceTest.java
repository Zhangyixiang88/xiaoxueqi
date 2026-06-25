package com.eduresource;

import com.eduresource.model.dto.LikeToggleRequest;
import com.eduresource.model.entity.LikeRecord;
import com.eduresource.model.enums.CommentTargetType;
import com.eduresource.model.vo.LikeStatusVO;
import com.eduresource.repository.LikeRecordRepository;
import com.eduresource.repository.ResourceRepository;
import com.eduresource.repository.WorkRepository;
import com.eduresource.security.SecurityUtils;
import com.eduresource.service.LikeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("LikeService Unit Tests")
class LikeServiceTest {

    @Mock
    private LikeRecordRepository likeRecordRepository;
    @Mock
    private ResourceRepository resourceRepository;
    @Mock
    private WorkRepository workRepository;
    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private LikeService likeService;

    private LikeToggleRequest request;
    private Long userId;
    private Long targetId;

    @BeforeEach
    void setUp() {
        userId = 1L;
        targetId = 100L;
        request = LikeToggleRequest.builder()
                .targetType("RESOURCE")
                .targetId(targetId)
                .build();

        when(securityUtils.getCurrentUserId()).thenReturn(userId);
    }

    @Test
    @DisplayName("toggleLike should create like and return liked=true when no existing like")
    void testToggleLikeCreate() {
        when(likeRecordRepository.findByUserIdAndTargetTypeAndTargetId(
                userId, CommentTargetType.RESOURCE, targetId))
                .thenReturn(Optional.empty());
        when(likeRecordRepository.save(any(LikeRecord.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(likeRecordRepository.countByTarget(CommentTargetType.RESOURCE, targetId))
                .thenReturn(1L);

        LikeStatusVO result = likeService.toggleLike(request);

        assertNotNull(result);
        assertTrue(result.getLiked());
        assertEquals(1L, result.getLikeCount());

        verify(likeRecordRepository).save(any(LikeRecord.class));
    }

    @Test
    @DisplayName("toggleLike should delete like and return liked=false when existing like")
    void testToggleLikeRemove() {
        LikeRecord existing = LikeRecord.builder()
                .id(1L).userId(userId)
                .targetType(CommentTargetType.RESOURCE).targetId(targetId)
                .build();

        when(likeRecordRepository.findByUserIdAndTargetTypeAndTargetId(
                userId, CommentTargetType.RESOURCE, targetId))
                .thenReturn(Optional.of(existing));
        when(likeRecordRepository.countByTarget(CommentTargetType.RESOURCE, targetId))
                .thenReturn(0L);

        LikeStatusVO result = likeService.toggleLike(request);

        assertNotNull(result);
        assertFalse(result.getLiked());
        assertEquals(0L, result.getLikeCount());

        verify(likeRecordRepository).delete(existing);
        verify(likeRecordRepository, never()).save(any());
    }
}
