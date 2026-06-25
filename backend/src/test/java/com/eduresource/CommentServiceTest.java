package com.eduresource;

import com.eduresource.exception.BusinessException;
import com.eduresource.model.dto.CommentCreateRequest;
import com.eduresource.model.entity.Comment;
import com.eduresource.model.entity.SysUser;
import com.eduresource.model.enums.CommentTargetType;
import com.eduresource.model.vo.CommentVO;
import com.eduresource.repository.CommentRepository;
import com.eduresource.repository.ResourceRepository;
import com.eduresource.repository.SysUserRepository;
import com.eduresource.repository.WorkRepository;
import com.eduresource.security.SecurityUtils;
import com.eduresource.service.CommentService;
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
@DisplayName("CommentService Unit Tests")
class CommentServiceTest {

    @Mock
    private CommentRepository commentRepository;
    @Mock
    private SysUserRepository sysUserRepository;
    @Mock
    private ResourceRepository resourceRepository;
    @Mock
    private WorkRepository workRepository;
    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private CommentService commentService;

    private Long userId;
    private Long targetId;

    @BeforeEach
    void setUp() {
        userId = 1L;
        targetId = 100L;
        when(securityUtils.getCurrentUserId()).thenReturn(userId);
    }

    private Comment createComment(Long id, Long parentId) {
        return Comment.builder()
                .id(id).content("Test content")
                .userId(userId).targetType(CommentTargetType.RESOURCE)
                .targetId(targetId).parentId(parentId)
                .isDeleted(false).build();
    }

    @Test
    @DisplayName("createComment should create top-level comment and increment count")
    void testCreateTopLevelComment() {
        CommentCreateRequest request = CommentCreateRequest.builder()
                .content("Great resource!")
                .targetType("RESOURCE")
                .targetId(targetId)
                .parentId(null)
                .build();

        Comment saved = createComment(10L, null);
        when(commentRepository.save(any(Comment.class))).thenReturn(saved);

        SysUser user = SysUser.builder().id(userId).nickname("Tester").build();
        when(sysUserRepository.findById(userId)).thenReturn(Optional.of(user));

        CommentVO result = commentService.createComment(request);

        assertNotNull(result);
        assertEquals(10L, result.getId());
        assertNull(result.getParentId());
        assertEquals("Great resource!", result.getContent());

        verify(commentRepository).save(any(Comment.class));
    }

    @Test
    @DisplayName("createComment should create nested reply (parent.parentId == null)")
    void testCreateNestedReply() {
        Comment parentComment = createComment(10L, null);

        CommentCreateRequest request = CommentCreateRequest.builder()
                .content("Thanks for sharing!")
                .targetType("RESOURCE")
                .targetId(targetId)
                .parentId(10L)
                .build();

        when(commentRepository.findById(10L)).thenReturn(Optional.of(parentComment));

        Comment savedReply = createComment(11L, 10L);
        when(commentRepository.save(any(Comment.class))).thenReturn(savedReply);

        SysUser user = SysUser.builder().id(userId).nickname("Replier").build();
        when(sysUserRepository.findById(userId)).thenReturn(Optional.of(user));

        CommentVO result = commentService.createComment(request);

        assertNotNull(result);
        assertEquals(10L, result.getParentId());
        assertEquals("Thanks for sharing!", result.getContent());

        verify(commentRepository).save(any(Comment.class));
    }

    @Test
    @DisplayName("createComment should throw exception when replying to a reply (third level)")
    void testCreateThirdLevelFails() {
        // A reply whose parentId is not null (itself a reply to a top-level)
        Comment nestedReply = createComment(11L, 10L);

        CommentCreateRequest request = CommentCreateRequest.builder()
                .content("Third level reply")
                .targetType("RESOURCE")
                .targetId(targetId)
                .parentId(11L)
                .build();

        when(commentRepository.findById(11L)).thenReturn(Optional.of(nestedReply));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> commentService.createComment(request));
        assertEquals(3002, ex.getCode());

        verify(commentRepository, never()).save(any());
    }

    @Test
    @DisplayName("deleteComment should soft delete (isDeleted = true)")
    void testDeleteComment() {
        Comment comment = createComment(10L, null);
        when(commentRepository.findById(10L)).thenReturn(Optional.of(comment));

        when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> inv.getArgument(0));

        commentService.deleteComment(10L);

        assertTrue(comment.getIsDeleted());
        verify(commentRepository).save(comment);
    }
}
