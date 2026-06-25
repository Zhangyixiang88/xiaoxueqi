package com.eduresource.controller;

import com.eduresource.model.dto.ApiResponse;
import com.eduresource.model.enums.MajorCategory;
import com.eduresource.model.vo.TagVO;
import com.eduresource.service.CategoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/tags")
@RequiredArgsConstructor
public class TagController {

    private final CategoryService categoryService;

    @GetMapping
    public ApiResponse<List<TagVO>> getAllTags(@RequestParam(required = false) String majorCategory) {
        MajorCategory mc = null;
        if (majorCategory != null && !majorCategory.isBlank()) {
            try {
                mc = MajorCategory.valueOf(majorCategory.toUpperCase());
            } catch (IllegalArgumentException e) {
                mc = null;
            }
        }
        List<TagVO> tags = categoryService.getAllTags(mc);
        return ApiResponse.success(tags);
    }

    @GetMapping("/by-category/{categoryId}")
    public ApiResponse<List<TagVO>> getTagsByCategory(@PathVariable Long categoryId,
                                                       @RequestParam(required = false) String majorCategory) {
        List<TagVO> tags = categoryService.getTagsByCategory(categoryId, majorCategory);
        return ApiResponse.success(tags);
    }
}
