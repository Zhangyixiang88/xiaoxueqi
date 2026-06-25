package com.eduresource.service;

import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import com.eduresource.model.dto.CompetitionScoreRequest;
import com.eduresource.model.entity.Competition;
import com.eduresource.model.entity.CompetitionLottery;
import com.eduresource.model.entity.CompetitionScore;
import com.eduresource.model.entity.CompetitionSubmission;
import com.eduresource.model.enums.CompetitionStatus;
import com.eduresource.model.vo.CompetitionRankingVO;
import com.eduresource.model.vo.CompetitionScoreVO;
import com.eduresource.repository.CompetitionJudgeRepository;
import com.eduresource.repository.CompetitionLotteryRepository;
import com.eduresource.repository.CompetitionRepository;
import com.eduresource.repository.CompetitionScoreRepository;
import com.eduresource.repository.CompetitionSubmissionRepository;
import com.eduresource.repository.SysUserRepository;
import com.eduresource.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CompetitionScoreService {

    private final CompetitionScoreRepository competitionScoreRepository;
    private final CompetitionSubmissionRepository competitionSubmissionRepository;
    private final CompetitionJudgeRepository competitionJudgeRepository;
    private final CompetitionRepository competitionRepository;
    private final CompetitionLotteryRepository competitionLotteryRepository;
    private final SysUserRepository sysUserRepository;
    private final SecurityUtils securityUtils;

    @Transactional
    public CompetitionScoreVO submitScore(Long competitionId,
                                          CompetitionScoreRequest request,
                                          Long judgeId) {
        Competition competition = competitionRepository.findById(competitionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMPETITION_NOT_FOUND));

        if (competition.getStatus() != CompetitionStatus.REVIEWING) {
            throw new BusinessException(ErrorCode.COMPETITION_STATUS_ILLEGAL,
                    "当前竞赛状态不可打分，状态：" + competition.getStatus());
        }

        // Check judge is assigned to this competition
        if (!competitionJudgeRepository.existsByCompetitionIdAndJudgeId(
                competitionId, judgeId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED,
                    "您不是该竞赛的评委");
        }

        // Check score range 0-100
        if (request.getScore().compareTo(BigDecimal.ZERO) < 0
                || request.getScore().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BusinessException(ErrorCode.SCORE_OUT_OF_RANGE);
        }

        // Check submission exists and belongs to this competition
        CompetitionSubmission submission = competitionSubmissionRepository
                .findById(request.getSubmissionId())
                .orElseThrow(() -> new BusinessException(ErrorCode.COMPETITION_NOT_FOUND,
                        "参赛作品不存在"));

        if (!submission.getCompetitionId().equals(competitionId)) {
            throw new BusinessException(ErrorCode.COMPETITION_STATUS_ILLEGAL,
                    "该作品不属于此竞赛");
        }

        // Create or update score (UK on submission_id + judge_id)
        CompetitionScore score = competitionScoreRepository
                .findBySubmissionIdAndJudgeId(request.getSubmissionId(), judgeId)
                .orElse(CompetitionScore.builder()
                        .submissionId(request.getSubmissionId())
                        .judgeId(judgeId)
                        .build());

        score.setScore(request.getScore().setScale(2, RoundingMode.HALF_UP));
        score.setComment(request.getComment());
        score = competitionScoreRepository.save(score);

        log.info("Score submitted: submissionId={}, judgeId={}, score={}",
                request.getSubmissionId(), judgeId, request.getScore());
        return mapToVO(score);
    }

    public List<CompetitionScoreVO> getMyScores(Long competitionId, Long judgeId) {
        Competition competition = competitionRepository.findById(competitionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMPETITION_NOT_FOUND));

        // Get all submissions for this competition
        List<Long> submissionIds = competitionSubmissionRepository
                .findByCompetitionId(competitionId).stream()
                .map(CompetitionSubmission::getId)
                .collect(Collectors.toList());

        // Get all scores by this judge
        List<CompetitionScore> allScores =
                competitionScoreRepository.findByJudgeId(judgeId);

        return allScores.stream()
                .filter(s -> submissionIds.contains(s.getSubmissionId()))
                .map(this::mapToVO)
                .collect(Collectors.toList());
    }

    public List<CompetitionScoreVO> getSubmissionScores(Long submissionId) {
        CompetitionSubmission submission = competitionSubmissionRepository
                .findById(submissionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMPETITION_NOT_FOUND,
                        "参赛作品不存在"));

        List<CompetitionScore> scores =
                competitionScoreRepository.findBySubmissionId(submissionId);

        return scores.stream()
                .map(this::mapToVO)
                .collect(Collectors.toList());
    }

    public List<CompetitionRankingVO> getRankings(Long competitionId) {
        Competition competition = competitionRepository.findById(competitionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMPETITION_NOT_FOUND));

        List<CompetitionSubmission> submissions =
                competitionSubmissionRepository.findByCompetitionId(competitionId);

        // Build ranking entries
        List<CompetitionRankingVO> rankings = new ArrayList<>();
        for (CompetitionSubmission submission : submissions) {
            List<CompetitionScore> scores =
                    competitionScoreRepository.findBySubmissionId(submission.getId());

            BigDecimal averageScore = calculateAverageScore(scores);

            BigDecimal highestScore = null;
            BigDecimal lowestScore = null;
            if (!scores.isEmpty()) {
                highestScore = scores.stream()
                        .map(CompetitionScore::getScore)
                        .max(BigDecimal::compareTo)
                        .orElse(BigDecimal.ZERO);
                lowestScore = scores.stream()
                        .map(CompetitionScore::getScore)
                        .min(BigDecimal::compareTo)
                        .orElse(BigDecimal.ZERO);
            }

            Integer lotteryNumber = null;
            CompetitionLottery lottery =
                    competitionLotteryRepository.findBySubmissionId(submission.getId())
                            .orElse(null);
            if (lottery != null) {
                lotteryNumber = lottery.getLotteryNumber();
            }

            rankings.add(CompetitionRankingVO.builder()
                    .lotteryNumber(lotteryNumber)
                    .projectName(submission.getProjectName())
                    .averageScore(averageScore)
                    .highestScore(highestScore)
                    .lowestScore(lowestScore)
                    .judgeCount(scores.size())
                    .build());
        }

        // Sort by average score desc, then lottery number asc
        rankings.sort(Comparator
                .comparing(CompetitionRankingVO::getAverageScore,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(CompetitionRankingVO::getLotteryNumber,
                        Comparator.nullsLast(Comparator.naturalOrder())));

        return rankings;
    }

    public BigDecimal calculateAverageScore(List<CompetitionScore> scores) {
        if (scores == null || scores.isEmpty()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        if (scores.size() == 1) {
            return scores.get(0).getScore().setScale(2, RoundingMode.HALF_UP);
        }

        if (scores.size() == 2) {
            BigDecimal sum = scores.get(0).getScore().add(scores.get(1).getScore());
            return sum.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
        }

        // >= 3: remove highest and lowest, average the rest
        BigDecimal min = scores.get(0).getScore();
        BigDecimal max = scores.get(0).getScore();
        BigDecimal sum = BigDecimal.ZERO;

        for (CompetitionScore score : scores) {
            BigDecimal s = score.getScore();
            if (s.compareTo(min) < 0) {
                min = s;
            }
            if (s.compareTo(max) > 0) {
                max = s;
            }
            sum = sum.add(s);
        }

        sum = sum.subtract(min).subtract(max);
        int count = scores.size() - 2;
        return sum.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }

    private CompetitionScoreVO mapToVO(CompetitionScore score) {
        String judgeName = sysUserRepository.findById(score.getJudgeId())
                .map(user -> user.getNickname() != null ? user.getNickname() : user.getUsername())
                .orElse(null);

        return CompetitionScoreVO.builder()
                .id(score.getId())
                .submissionId(score.getSubmissionId())
                .judgeId(score.getJudgeId())
                .judgeName(judgeName)
                .score(score.getScore())
                .comment(score.getComment())
                .createdAt(score.getCreatedAt())
                .build();
    }
}
