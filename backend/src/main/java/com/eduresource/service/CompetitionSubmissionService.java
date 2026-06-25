package com.eduresource.service;

import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import com.eduresource.model.dto.CompetitionSubmitRequest;
import com.eduresource.model.entity.Competition;
import com.eduresource.model.entity.CompetitionLottery;
import com.eduresource.model.entity.CompetitionScore;
import com.eduresource.model.entity.CompetitionSubmission;
import com.eduresource.model.enums.CompetitionStatus;
import com.eduresource.model.vo.CompetitionScoreVO;
import com.eduresource.model.vo.CompetitionSubmissionVO;
import com.eduresource.repository.CompetitionLotteryRepository;
import com.eduresource.repository.CompetitionRepository;
import com.eduresource.repository.CompetitionScoreRepository;
import com.eduresource.repository.CompetitionSubmissionRepository;
import com.eduresource.repository.SysUserRepository;
import com.eduresource.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CompetitionSubmissionService {

    private final CompetitionSubmissionRepository competitionSubmissionRepository;
    private final CompetitionRepository competitionRepository;
    private final CompetitionLotteryRepository competitionLotteryRepository;
    private final CompetitionScoreRepository competitionScoreRepository;
    private final SysUserRepository sysUserRepository;
    private final SecurityUtils securityUtils;

    @Transactional
    public CompetitionSubmissionVO submitEntry(Long competitionId,
                                               CompetitionSubmitRequest request,
                                               Long submitterId) {
        Competition competition = competitionRepository.findById(competitionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMPETITION_NOT_FOUND));

        if (competition.getStatus() != CompetitionStatus.OPEN) {
            throw new BusinessException(ErrorCode.COMPETITION_STATUS_ILLEGAL,
                    "竞赛未开放提交，当前状态：" + competition.getStatus());
        }

        if (competition.getEndTime() != null
                && LocalDateTime.now().isAfter(competition.getEndTime())) {
            throw new BusinessException(ErrorCode.DEADLINE_EXCEEDED,
                    "已超出竞赛截止时间：" + competition.getEndTime());
        }

        if (competitionSubmissionRepository.existsByCompetitionIdAndSubmitterId(
                competitionId, submitterId)) {
            throw new BusinessException(ErrorCode.ALREADY_SUBMITTED);
        }

        CompetitionSubmission submission = CompetitionSubmission.builder()
                .competitionId(competitionId)
                .submitterId(submitterId)
                .projectName(request.getProjectName())
                .description(request.getDescription())
                .videoUrl(request.getVideoUrl())
                .teamMembers(request.getTeamMembers())
                .build();

        submission = competitionSubmissionRepository.save(submission);

        log.info("Submission created: id={}, competitionId={}, submitterId={}",
                submission.getId(), competitionId, submitterId);
        return mapToVO(submission);
    }

    public List<CompetitionSubmissionVO> getSubmissions(Long competitionId) {
        competitionRepository.findById(competitionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMPETITION_NOT_FOUND));

        List<CompetitionSubmission> submissions =
                competitionSubmissionRepository.findByCompetitionId(competitionId);

        return submissions.stream()
                .map(this::mapToVO)
                .collect(Collectors.toList());
    }

    public CompetitionSubmissionVO getMySubmission(Long competitionId, Long userId) {
        CompetitionSubmission submission = competitionSubmissionRepository
                .findByCompetitionIdAndSubmitterId(competitionId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMPETITION_NOT_FOUND,
                        "未找到您的参赛作品"));

        return mapToVO(submission);
    }

    public CompetitionSubmissionVO getSubmissionDetail(Long submissionId) {
        CompetitionSubmission submission = competitionSubmissionRepository
                .findById(submissionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMPETITION_NOT_FOUND,
                        "参赛作品不存在"));

        return mapToVO(submission);
    }

    @Transactional
    public Integer drawLottery(Long submissionId) {
        CompetitionSubmission submission = competitionSubmissionRepository
                .findById(submissionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMPETITION_NOT_FOUND,
                        "参赛作品不存在"));

        Competition competition = competitionRepository.findById(
                        submission.getCompetitionId())
                .orElseThrow(() -> new BusinessException(ErrorCode.COMPETITION_NOT_FOUND));

        if (competition.getStatus() != CompetitionStatus.LOTTERY) {
            throw new BusinessException(ErrorCode.COMPETITION_STATUS_ILLEGAL,
                    "当前竞赛状态不可抽签，状态：" + competition.getStatus());
        }

        // Check if already drawn
        competitionLotteryRepository.findBySubmissionId(submissionId)
                .ifPresent(existing -> {
                    throw new BusinessException(ErrorCode.COMPETITION_STATUS_ILLEGAL,
                            "该作品已抽签，号码：" + existing.getLotteryNumber());
                });

        int submissionCount = (int) competitionSubmissionRepository
                .countByCompetition(submission.getCompetitionId());

        boolean saved = false;
        int lotteryNumber = 0;
        int retries = 0;
        while (!saved && retries < 10) {
            try {
                lotteryNumber = ThreadLocalRandom.current().nextInt(1, submissionCount + 1);
                CompetitionLottery lottery = CompetitionLottery.builder()
                        .submissionId(submissionId)
                        .lotteryNumber(lotteryNumber)
                        .build();
                competitionLotteryRepository.save(lottery);
                competitionLotteryRepository.flush();
                saved = true;
            } catch (DataIntegrityViolationException e) {
                retries++;
                log.warn("Draw lottery conflict for submission {}: retry {}/10",
                        submissionId, retries);
            }
        }

        if (!saved) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "抽签失败：重试10次后仍无法分配号码");
        }

        log.info("Submission {} drew lottery number {}", submissionId, lotteryNumber);
        return lotteryNumber;
    }

    public CompetitionSubmissionVO getMyLotteryResult(Long competitionId, Long userId) {
        CompetitionSubmission submission = competitionSubmissionRepository
                .findByCompetitionIdAndSubmitterId(competitionId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMPETITION_NOT_FOUND,
                        "未找到您的参赛作品"));

        return mapToVO(submission);
    }

    private CompetitionSubmissionVO mapToVO(CompetitionSubmission submission) {
        Integer lotteryNumber = null;
        CompetitionLottery lottery =
                competitionLotteryRepository.findBySubmissionId(submission.getId())
                        .orElse(null);
        if (lottery != null) {
            lotteryNumber = lottery.getLotteryNumber();
        }

        List<CompetitionScore> scores =
                competitionScoreRepository.findBySubmissionId(submission.getId());

        BigDecimal averageScore = null;
        List<CompetitionScoreVO> scoreVOs = Collections.emptyList();
        if (!scores.isEmpty()) {
            averageScore = calculateAverageScore(scores);
            scoreVOs = scores.stream().map(this::mapScoreToVO).collect(Collectors.toList());
        }

        return CompetitionSubmissionVO.builder()
                .id(submission.getId())
                .competitionId(submission.getCompetitionId())
                .projectName(submission.getProjectName())
                .description(submission.getDescription())
                .videoUrl(submission.getVideoUrl())
                .teamMembers(submission.getTeamMembers())
                .lotteryNumber(lotteryNumber)
                .averageScore(averageScore)
                .scores(scoreVOs)
                .createdAt(submission.getCreatedAt())
                .build();
    }

    private CompetitionScoreVO mapScoreToVO(CompetitionScore score) {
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

    private BigDecimal calculateAverageScore(List<CompetitionScore> scores) {
        if (scores.isEmpty()) {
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
}
