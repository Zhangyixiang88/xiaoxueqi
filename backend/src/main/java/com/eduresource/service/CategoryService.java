package com.eduresource.service;

import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import com.eduresource.model.entity.SysCategory;
import com.eduresource.model.entity.SysTag;
import com.eduresource.model.enums.MajorCategory;
import com.eduresource.model.vo.CategoryVO;
import com.eduresource.model.vo.TagVO;
import com.eduresource.repository.SysCategoryRepository;
import com.eduresource.repository.SysTagRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryService {

    private final SysCategoryRepository sysCategoryRepository;
    private final SysTagRepository sysTagRepository;

    /**
     * Get all categories as a tree structure.
     * Root categories have parentId = null.
     */
    public List<CategoryVO> getCategories() {
        List<SysCategory> allCategories = sysCategoryRepository.findAll();

        // Separate roots and children
        Map<Long, List<SysCategory>> childrenMap = allCategories.stream()
                .filter(c -> c.getParentId() != null)
                .collect(Collectors.groupingBy(SysCategory::getParentId));

        List<SysCategory> roots = allCategories.stream()
                .filter(c -> c.getParentId() == null)
                .collect(Collectors.toList());

        return roots.stream()
                .map(root -> buildCategoryTree(root, childrenMap))
                .collect(Collectors.toList());
    }

    /**
     * Get a single category by ID.
     */
    public CategoryVO getCategoryById(Long id) {
        SysCategory category = sysCategoryRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.CATEGORY_NOT_FOUND));

        return CategoryVO.builder()
                .id(category.getId())
                .name(category.getName())
                .parentId(category.getParentId())
                .sortOrder(category.getSortOrder())
                .majorCategory(category.getMajorCategory().name())
                .children(new ArrayList<>())
                .build();
    }

    /**
     * Get tags filtered by category ID and majorCategory.
     */
    public List<TagVO> getTagsByCategory(Long categoryId, String majorCategory) {
        MajorCategory mc = null;
        if (majorCategory != null && !majorCategory.isBlank()) {
            try {
                mc = MajorCategory.valueOf(majorCategory.toUpperCase());
            } catch (IllegalArgumentException e) {
                mc = null;
            }
        }

        List<SysTag> tags;
        if (mc != null) {
            tags = sysTagRepository.findByMajorCategory(mc);
        } else {
            tags = sysTagRepository.findAll();
        }

        return tags.stream()
                .map(tag -> TagVO.builder()
                        .id(tag.getId())
                        .name(tag.getName())
                        .majorCategory(tag.getMajorCategory().name())
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * Get all tags for a major category.
     */
    public List<TagVO> getAllTags(MajorCategory majorCategory) {
        List<SysTag> tags;
        if (majorCategory != null) {
            tags = sysTagRepository.findByMajorCategory(majorCategory);
        } else {
            tags = sysTagRepository.findAll();
        }

        return tags.stream()
                .map(tag -> TagVO.builder()
                        .id(tag.getId())
                        .name(tag.getName())
                        .majorCategory(tag.getMajorCategory().name())
                        .build())
                .collect(Collectors.toList());
    }

    // ==================== Helper ====================

    private CategoryVO buildCategoryTree(SysCategory node, Map<Long, List<SysCategory>> childrenMap) {
        List<CategoryVO> children = childrenMap.getOrDefault(node.getId(), new ArrayList<>())
                .stream()
                .map(child -> buildCategoryTree(child, childrenMap))
                .collect(Collectors.toList());

        return CategoryVO.builder()
                .id(node.getId())
                .name(node.getName())
                .parentId(node.getParentId())
                .sortOrder(node.getSortOrder())
                .majorCategory(node.getMajorCategory().name())
                .children(children)
                .build();
    }
}
