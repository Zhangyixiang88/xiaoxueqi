package com.eduresource.controller;

import com.eduresource.model.dto.ApiResponse;
import com.eduresource.model.dto.CompetitionScoreRequest;
import com.eduresource.model.vo.CompetitionScoreVO;
import com.eduresource.model.vo.CompetitionSubmissionVO;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/judge/competition")
@RequiredArgsConstructor
public class CompetitionJudgeController {

    private final CompetitionService competitionService;
    private final CompetitionSubmissionService competitionSubmissionService;
    private final CompetitionScoreService competitionScoreService;
    private final SecurityUtils securityUtils;

    @GetMapping("/{id}/submissions")
    @PreAuthorize("hasAnyRole('JUDGE','ADMIN')")
    public ApiResponse<List<CompetitionSubmissionVO>> getSubmissions(@PathVariable Long id) {
        List<CompetitionSubmissionVO> submissions = competitionSubmissionService.getSubmissions(id);
        // Blind review: only show lottery number + project name + video URL, hide submitter info
        List<CompetitionSubmissionVO> blindList = submissions.stream()
                .map(s -> CompetitionSubmissionVO.builder()
                        .id(s.getId())
                        .competitionId(s.getCompetitionId())
                        .projectName(s.getProjectName())
                        .videoUrl(s.getVideoUrl())
                        .lotteryNumber(s.getLotteryNumber())
                        .averageScore(s.getAverageScore())
                        .scores(s.getScores())
                        .createdAt(s.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
        return ApiResponse.success(blindList);
    }

    @PostMapping("/{id}/score")
    @PreAuthorize("hasAnyRole('JUDGE','ADMIN')")
    public ApiResponse<CompetitionScoreVO> submitScore(
            @PathVariable Long id,
            @Valid @RequestBody CompetitionScoreRequest body) {
        Long judgeId = securityUtils.getCurrentUserId();
        CompetitionScoreVO vo = competitionScoreService.submitScore(id, body, judgeId);
        return ApiResponse.success(vo);
    }

    @GetMapping("/{id}/my-scores")
    @PreAuthorize("hasAnyRole('JUDGE','ADMIN')")
    public ApiResponse<List<CompetitionScoreVO>> getMyScores(@PathVariable Long id) {
        Long judgeId = securityUtils.getCurrentUserId();
        List<CompetitionScoreVO> scores = competitionScoreService.getMyScores(id, judgeId);
        return ApiResponse.success(scores);
    }
}
