package com.eduresource;

import com.eduresource.exception.BusinessException;
import com.eduresource.model.dto.ResourceUpdateRequest;
import com.eduresource.model.entity.Resource;
import com.eduresource.model.enums.ResourceStatus;
import com.eduresource.model.vo.ResourceVO;
import com.eduresource.repository.ResourceRepository;
import com.eduresource.repository.ResourceTagRepository;
import com.eduresource.repository.SysCategoryRepository;
import com.eduresource.repository.SysTagRepository;
import com.eduresource.repository.SysUserRepository;
import com.eduresource.repository.LikeRecordRepository;
import com.eduresource.repository.ResourceContentRepository;
import com.eduresource.security.SecurityUtils;
import com.eduresource.service.AudioProcessService;
import com.eduresource.service.FileProcessService;
import com.eduresource.service.NotificationService;
import com.eduresource.service.ResourceService;
import com.eduresource.service.ResourceStatusService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ResourceStatusService Unit Tests — 7-State Review Workflow")
class ResourceStatusServiceTest {

    @Mock
    private ResourceRepository resourceRepository;
    @Mock
    private ResourceTagRepository resourceTagRepository;
    @Mock
    private SysTagRepository sysTagRepository;
    @Mock
    private SysCategoryRepository sysCategoryRepository;
    @Mock
    private SysUserRepository sysUserRepository;
    @Mock
    private LikeRecordRepository likeRecordRepository;
    @Mock
    private ResourceContentRepository resourceContentRepository;
    @Mock
    private SecurityUtils securityUtils;
    @Mock
    private FileProcessService fileProcessService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AudioProcessService audioProcessService;

    private ResourceStatusService resourceStatusService;
    private ResourceService resourceService;

    private Long resourceId;
    private Long reviewerId;

    @BeforeEach
    void setUp() {
        resourceStatusService = new ResourceStatusService(
                resourceRepository, resourceTagRepository, sysTagRepository);
        resourceService = new ResourceService(
                resourceRepository, resourceTagRepository, sysTagRepository,
                sysCategoryRepository, sysUserRepository, likeRecordRepository,
                resourceContentRepository, securityUtils, fileProcessService, notificationService,
                audioProcessService);
        resourceId = 1L;
        reviewerId = 100L;
    }

    // Helper to create resource with given status
    private Resource createResource(ResourceStatus status) {
        return Resource.builder()
                .id(resourceId).title("Test Resource").description("desc")
                .uploaderId(10L).status(status).version(1)
                .viewCount(0L).likeCount(0L).commentCount(0L).downloadCount(0L)
                .build();
    }

    // ---- Submit from Draft (ResourceService) ----

    @Test
    @DisplayName("submitResource: DRAFT → PENDING_REVIEW")
    void testSubmitFromDraft() {
        Resource resource = createResource(ResourceStatus.DRAFT);

        when(resourceRepository.findById(resourceId)).thenReturn(Optional.of(resource));
        when(resourceRepository.save(any(Resource.class))).thenAnswer(inv -> inv.getArgument(0));
        when(resourceTagRepository.findByResourceId(resourceId)).thenReturn(Collections.emptyList());

        ResourceVO result = resourceService.submitResource(resourceId);

        assertNotNull(result);
        assertEquals(ResourceStatus.PENDING_REVIEW, resource.getStatus());
        assertNotNull(resource.getSubmittedAt());
        assertEquals("PENDING_REVIEW", result.getStatus());

        verify(resourceRepository).save(resource);
    }

    // ---- Claim Resource ----

    @Test
    @DisplayName("claimResource: PENDING_REVIEW → UNDER_REVIEW, reviewerId set")
    void testClaimResource() {
        Resource resource = createResource(ResourceStatus.PENDING_REVIEW);

        when(resourceRepository.findById(resourceId)).thenReturn(Optional.of(resource));
        when(resourceRepository.save(any(Resource.class))).thenAnswer(inv -> inv.getArgument(0));
        when(resourceTagRepository.findByResourceId(resourceId)).thenReturn(Collections.emptyList());

        ResourceVO result = resourceStatusService.claimResource(resourceId, reviewerId);

        assertNotNull(result);
        assertEquals(ResourceStatus.UNDER_REVIEW, resource.getStatus());
        assertEquals(reviewerId, resource.getReviewerId());
        assertEquals("UNDER_REVIEW", result.getStatus());

        verify(resourceRepository).save(resource);
    }

    @Test
    @DisplayName("claimResource should throw BusinessException(3003) when already UNDER_REVIEW")
    void testClaimAlreadyClaimed() {
        Resource resource = createResource(ResourceStatus.UNDER_REVIEW);

        when(resourceRepository.findById(resourceId)).thenReturn(Optional.of(resource));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> resourceStatusService.claimResource(resourceId, reviewerId));
        assertEquals(3003, ex.getCode());

        verify(resourceRepository, never()).save(any());
    }

    // ---- Approve Resource ----

    @Test
    @DisplayName("approveResource: UNDER_REVIEW → APPROVED")
    void testApproveResource() {
        Resource resource = createResource(ResourceStatus.UNDER_REVIEW);

        when(resourceRepository.findById(resourceId)).thenReturn(Optional.of(resource));
        when(resourceRepository.save(any(Resource.class))).thenAnswer(inv -> inv.getArgument(0));
        when(resourceTagRepository.findByResourceId(resourceId)).thenReturn(Collections.emptyList());

        ResourceVO result = resourceStatusService.approveResource(resourceId, reviewerId);

        assertNotNull(result);
        assertEquals(ResourceStatus.APPROVED, resource.getStatus());
        assertNotNull(resource.getReviewedAt());
        assertEquals("APPROVED", result.getStatus());

        verify(resourceRepository).save(resource);
    }

    // ---- Reject Resource ----

    @Test
    @DisplayName("rejectResource: UNDER_REVIEW → REJECTED with reason")
    void testRejectResource() {
        Resource resource = createResource(ResourceStatus.UNDER_REVIEW);
        String reason = "Content does not meet quality standards";

        when(resourceRepository.findById(resourceId)).thenReturn(Optional.of(resource));
        when(resourceRepository.save(any(Resource.class))).thenAnswer(inv -> inv.getArgument(0));
        when(resourceTagRepository.findByResourceId(resourceId)).thenReturn(Collections.emptyList());

        ResourceVO result = resourceStatusService.rejectResource(resourceId, reviewerId, reason);

        assertNotNull(result);
        assertEquals(ResourceStatus.REJECTED, resource.getStatus());
        assertEquals(reason, resource.getRejectReason());
        assertNotNull(resource.getReviewedAt());
        assertEquals("REJECTED", result.getStatus());

        verify(resourceRepository).save(resource);
    }

    // ---- Publish Resource ----

    @Test
    @DisplayName("publishResource: APPROVED → PUBLISHED")
    void testPublishResource() {
        Resource resource = createResource(ResourceStatus.APPROVED);

        when(resourceRepository.findById(resourceId)).thenReturn(Optional.of(resource));
        when(resourceRepository.save(any(Resource.class))).thenAnswer(inv -> inv.getArgument(0));
        when(resourceTagRepository.findByResourceId(resourceId)).thenReturn(Collections.emptyList());

        ResourceVO result = resourceStatusService.publishResource(resourceId);

        assertNotNull(result);
        assertEquals(ResourceStatus.PUBLISHED, resource.getStatus());
        assertNotNull(resource.getPublishedAt());
        assertEquals("PUBLISHED", result.getStatus());

        verify(resourceRepository).save(resource);
    }

    // ---- Invalid Status Transition ----

    @Test
    @DisplayName("publishResource should throw BusinessException(3002) when DRAFT")
    void testInvalidStatusTransition() {
        Resource resource = createResource(ResourceStatus.DRAFT);

        when(resourceRepository.findById(resourceId)).thenReturn(Optional.of(resource));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> resourceStatusService.publishResource(resourceId));
        assertEquals(3002, ex.getCode());

        verify(resourceRepository, never()).save(any());
    }

    @Test
    @DisplayName("approveResource should throw BusinessException(3002) when not UNDER_REVIEW")
    void testApproveFromDraftFails() {
        Resource resource = createResource(ResourceStatus.DRAFT);

        when(resourceRepository.findById(resourceId)).thenReturn(Optional.of(resource));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> resourceStatusService.approveResource(resourceId, reviewerId));
        assertEquals(3002, ex.getCode());
    }

    // ---- Resubmit Rejected (ResourceService) ----

    @Test
    @DisplayName("resubmitResource: REJECTED → PENDING_REVIEW, version increments")
    void testResubmitRejected() {
        Resource resource = createResource(ResourceStatus.REJECTED);
        resource.setRejectReason("Old reason");
        int oldVersion = resource.getVersion();

        ResourceUpdateRequest updateRequest = ResourceUpdateRequest.builder()
                .title("Updated Title").build();

        when(resourceRepository.findById(resourceId)).thenReturn(Optional.of(resource));
        when(resourceRepository.save(any(Resource.class))).thenAnswer(inv -> inv.getArgument(0));
        when(resourceTagRepository.findByResourceId(resourceId)).thenReturn(Collections.emptyList());

        ResourceVO result = resourceService.resubmitResource(resourceId, updateRequest);

        assertNotNull(result);
        assertEquals(ResourceStatus.PENDING_REVIEW, resource.getStatus());
        assertEquals(oldVersion + 1, resource.getVersion());
        assertNull(resource.getRejectReason());
        assertEquals("Updated Title", resource.getTitle());
        assertNotNull(resource.getSubmittedAt());

        verify(resourceRepository).save(resource);
    }
}
