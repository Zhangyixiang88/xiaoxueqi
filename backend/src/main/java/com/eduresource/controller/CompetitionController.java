package com.eduresource.controller;

import com.eduresource.model.dto.ApiResponse;
import com.eduresource.model.dto.CompetitionSubmitRequest;
import com.eduresource.model.dto.PageResponse;
import com.eduresource.model.enums.CompetitionStatus;
import com.eduresource.model.vo.CompetitionDetailVO;
import com.eduresource.model.vo.CompetitionRankingVO;
import com.eduresource.model.vo.CompetitionSubmissionVO;
import com.eduresource.model.vo.CompetitionVO;
import com.eduresource.security.SecurityUtils;
import com.eduresource.service.CompetitionScoreService;
import com.eduresource.service.CompetitionService;
import com.eduresource.service.CompetitionSubmissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/competition")
@RequiredArgsConstructor
public class CompetitionController {

    private final CompetitionService competitionService;
    private final CompetitionSubmissionService competitionSubmissionService;
    private final CompetitionScoreService competitionScoreService;
    private final SecurityUtils securityUtils;

    @GetMapping
    public ApiResponse<PageResponse<CompetitionVO>> listCompetitions(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        CompetitionStatus competitionStatus = null;
        if (status != null && !status.isBlank()) {
            try {
                competitionStatus = CompetitionStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                competitionStatus = null;
            }
        }
        PageResponse<CompetitionVO> result = competitionService.listCompetitions(competitionStatus, page, size);
        return ApiResponse.success(result);
    }

    @GetMapping("/{id}")
    public ApiResponse<CompetitionDetailVO> getCompetitionById(@PathVariable Long id) {
        CompetitionDetailVO vo = competitionService.getCompetitionById(id);
        return ApiResponse.success(vo);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CompetitionSubmissionVO> submitEntry(
            @PathVariable Long id,
            @RequestParam String projectName,
            @RequestParam String description,
            @RequestParam(required = false) String videoUrl,
            @RequestParam(required = false) String teamMembers) {
        Long userId = securityUtils.getCurrentUserId();
        CompetitionSubmitRequest request = CompetitionSubmitRequest.builder()
                .projectName(projectName)
                .description(description)
                .videoUrl(videoUrl)
                .teamMembers(teamMembers)
                .build();
        CompetitionSubmissionVO vo = competitionSubmissionService.submitEntry(id, request, userId);
        return ApiResponse.success(vo);
    }

    @GetMapping("/{id}/my-submission")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CompetitionSubmissionVO> getMySubmission(@PathVariable Long id) {
        Long userId = securityUtils.getCurrentUserId();
        CompetitionSubmissionVO vo = competitionSubmissionService.getMySubmission(id, userId);
        return ApiResponse.success(vo);
    }

    @PostMapping("/{id}/lottery")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Map<String, Object>> drawLottery(@PathVariable Long id) {
        Long userId = securityUtils.getCurrentUserId();
        CompetitionSubmissionVO submission = competitionSubmissionService.getMySubmission(id, userId);
        Integer lotteryNumber = competitionSubmissionService.drawLottery(submission.getId());
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("lotteryNumber", lotteryNumber);
        return ApiResponse.success(result);
    }

    @GetMapping("/{id}/my-lottery")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CompetitionSubmissionVO> getMyLotteryResult(@PathVariable Long id) {
        Long userId = securityUtils.getCurrentUserId();
        CompetitionSubmissionVO vo = competitionSubmissionService.getMyLotteryResult(id, userId);
        return ApiResponse.success(vo);
    }

    @GetMapping("/{id}/results")
    public ApiResponse<List<CompetitionRankingVO>> getRankings(@PathVariable Long id) {
        List<CompetitionRankingVO> rankings = competitionScoreService.getRankings(id);
        return ApiResponse.success(rankings);
    }

    @GetMapping("/{id}/submissions")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<CompetitionSubmissionVO>> getSubmissions(@PathVariable Long id) {
        List<CompetitionSubmissionVO> submissions = competitionSubmissionService.getSubmissions(id);
        return ApiResponse.success(submissions);
    }
}
