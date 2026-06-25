package com.eduresource.controller;

import com.eduresource.model.dto.ApiResponse;
import com.eduresource.model.dto.CompetitionCreateRequest;
import com.eduresource.model.dto.JudgeAssignRequest;
import com.eduresource.model.vo.CompetitionScoreVO;
import com.eduresource.model.vo.CompetitionSubmissionVO;
import com.eduresource.model.vo.CompetitionVO;
import com.eduresource.model.vo.UserVO;
import com.eduresource.security.SecurityUtils;
import com.eduresource.service.CompetitionScoreService;
import com.eduresource.service.CompetitionService;
import com.eduresource.service.CompetitionSubmissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/admin/competition")
@RequiredArgsConstructor
public class CompetitionAdminController {

    private final CompetitionService competitionService;
    private final CompetitionSubmissionService competitionSubmissionService;
    private final CompetitionScoreService competitionScoreService;
    private final SecurityUtils securityUtils;

    @PostMapping("/create")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<CompetitionVO> createCompetition(
            @Valid @RequestBody CompetitionCreateRequest body) {
        Long userId = securityUtils.getCurrentUserId();
        CompetitionVO vo = competitionService.createCompetition(body, userId);
        return ApiResponse.success(vo);
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> publishCompetition(@PathVariable Long id) {
        competitionService.publishCompetition(id);
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/close-submission")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> closeSubmission(@PathVariable Long id) {
        competitionService.closeSubmission(id);
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/assign-judges")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> assignJudges(
            @PathVariable Long id,
            @Valid @RequestBody JudgeAssignRequest body) {
        competitionService.assignJudges(id, body.getJudgeIds());
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/start-lottery")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> startLottery(@PathVariable Long id) {
        competitionService.startLottery(id);
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/start-review")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> startReview(@PathVariable Long id) {
        competitionService.startReview(id);
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> completeCompetition(@PathVariable Long id) {
        competitionService.completeCompetition(id);
        return ApiResponse.success(null);
    }

    @GetMapping("/{id}/all-scores")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<CompetitionSubmissionVO>> getAllScores(@PathVariable Long id) {
        List<CompetitionSubmissionVO> submissions = competitionSubmissionService.getSubmissions(id);
        // SubmissionVOs already include scores via the service's mapping
        return ApiResponse.success(submissions);
    }

    @GetMapping("/{id}/judges")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<UserVO>> getJudges(@PathVariable Long id) {
        List<UserVO> judges = competitionService.getJudges(id);
        return ApiResponse.success(judges);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<CompetitionVO> updateCompetition(
            @PathVariable Long id,
            @Valid @RequestBody CompetitionCreateRequest body) {
        CompetitionVO vo = competitionService.updateCompetition(id, body);
        return ApiResponse.success(vo);
    }
}
