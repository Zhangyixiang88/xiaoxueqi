package com.eduresource.service;

import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import com.eduresource.model.dto.CompetitionCreateRequest;
import com.eduresource.model.dto.PageResponse;
import com.eduresource.model.entity.Competition;
import com.eduresource.model.entity.CompetitionJudge;
import com.eduresource.model.entity.CompetitionLottery;
import com.eduresource.model.entity.CompetitionSubmission;
import com.eduresource.model.enums.AuditAction;
import com.eduresource.model.enums.CompetitionStatus;
import com.eduresource.model.vo.CompetitionDetailVO;
import com.eduresource.model.vo.CompetitionVO;
import com.eduresource.model.vo.UserVO;
import com.eduresource.repository.CompetitionJudgeRepository;
import com.eduresource.repository.CompetitionLotteryRepository;
import com.eduresource.repository.CompetitionRepository;
import com.eduresource.repository.CompetitionScoreRepository;
import com.eduresource.repository.CompetitionSubmissionRepository;
import com.eduresource.repository.SysUserRepository;
import com.eduresource.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CompetitionService {

    private final CompetitionRepository competitionRepository;
    private final CompetitionSubmissionRepository competitionSubmissionRepository;
    private final CompetitionJudgeRepository competitionJudgeRepository;
    private final CompetitionLotteryRepository competitionLotteryRepository;
    private final CompetitionScoreRepository competitionScoreRepository;
    private final SysUserRepository sysUserRepository;
    private final SecurityUtils securityUtils;
    private final AuditLogService auditLogService;

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Transactional
    public CompetitionVO createCompetition(CompetitionCreateRequest request, Long creatorId) {
        Competition competition = Competition.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .coverUrl(request.getCoverUrl())
                .startTime(parseDateTime(request.getStartTime()))
                .endTime(parseDateTime(request.getEndTime()))
                .status(CompetitionStatus.DRAFT)
                .createdBy(creatorId)
                .build();

        competition = competitionRepository.save(competition);

        auditLogService.log(creatorId, "competition", competition.getId(),
                AuditAction.CREATE, "创建竞赛：" + competition.getTitle(), null);

        log.info("Competition created: id={}, title={}, creatorId={}",
                competition.getId(), competition.getTitle(), creatorId);
        return mapToVO(competition);
    }

    @Transactional
    public CompetitionVO publishCompetition(Long id) {
        Competition competition = findCompetitionById(id);

        if (competition.getStatus() != CompetitionStatus.DRAFT) {
            throw new BusinessException(ErrorCode.COMPETITION_STATUS_ILLEGAL,
                    "只有草稿状态的竞赛才能发布，当前状态：" + competition.getStatus());
        }

        competition.setStatus(CompetitionStatus.OPEN);
        competition = competitionRepository.save(competition);

        Long currentUserId = securityUtils.getCurrentUserId();
        auditLogService.log(currentUserId, "competition", id,
                AuditAction.PUBLISH, "发布竞赛：" + competition.getTitle(), null);

        log.info("Competition {} published", id);
        return mapToVO(competition);
    }

    @Transactional
    public CompetitionVO updateCompetition(Long id, CompetitionCreateRequest request) {
        Competition competition = findCompetitionById(id);

        if (competition.getStatus() != CompetitionStatus.DRAFT
                && competition.getStatus() != CompetitionStatus.OPEN) {
            throw new BusinessException(ErrorCode.COMPETITION_STATUS_ILLEGAL,
                    "只有草稿或开放状态的竞赛才能修改，当前状态：" + competition.getStatus());
        }

        if (request.getTitle() != null) {
            competition.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            competition.setDescription(request.getDescription());
        }
        if (request.getCoverUrl() != null) {
            competition.setCoverUrl(request.getCoverUrl());
        }
        if (request.getStartTime() != null) {
            competition.setStartTime(parseDateTime(request.getStartTime()));
        }
        if (request.getEndTime() != null) {
            competition.setEndTime(parseDateTime(request.getEndTime()));
        }

        competition = competitionRepository.save(competition);

        Long currentUserId = securityUtils.getCurrentUserId();
        auditLogService.log(currentUserId, "competition", id,
                AuditAction.UPDATE, "更新竞赛：" + competition.getTitle(), null);

        log.info("Competition {} updated", id);
        return mapToVO(competition);
    }

    @Transactional
    public CompetitionVO closeSubmission(Long id) {
        Competition competition = findCompetitionById(id);

        if (competition.getStatus() != CompetitionStatus.OPEN) {
            throw new BusinessException(ErrorCode.COMPETITION_STATUS_ILLEGAL,
                    "只有开放状态的竞赛才能关闭提交，当前状态：" + competition.getStatus());
        }

        competition.setStatus(CompetitionStatus.SUBMISSION_CLOSED);
        competition = competitionRepository.save(competition);

        Long currentUserId = securityUtils.getCurrentUserId();
        auditLogService.log(currentUserId, "competition", id,
                AuditAction.UPDATE, "关闭竞赛提交：" + competition.getTitle(), null);

        log.info("Competition {} submission closed", id);
        return mapToVO(competition);
    }

    @Transactional
    public CompetitionVO startLottery(Long id) {
        Competition competition = findCompetitionById(id);

        if (competition.getStatus() != CompetitionStatus.SUBMISSION_CLOSED) {
            throw new BusinessException(ErrorCode.COMPETITION_STATUS_ILLEGAL,
                    "只有提交已关闭状态的竞赛才能开始抽签，当前状态：" + competition.getStatus());
        }

        List<CompetitionSubmission> submissions =
                competitionSubmissionRepository.findByCompetitionId(id);
        if (submissions.isEmpty()) {
            throw new BusinessException(ErrorCode.COMPETITION_STATUS_ILLEGAL,
                    "没有参赛作品，无法抽签");
        }

        int n = submissions.size();

        // Remove existing lottery records
        for (CompetitionSubmission submission : submissions) {
            competitionLotteryRepository.findBySubmissionId(submission.getId())
                    .ifPresent(competitionLotteryRepository::delete);
        }

        // Create shuffled numbers 1..N
        List<Integer> numbers = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            numbers.add(i);
        }
        Collections.shuffle(numbers, ThreadLocalRandom.current());

        for (int i = 0; i < n; i++) {
            CompetitionSubmission submission = submissions.get(i);
            int assignedNumber = numbers.get(i);

            boolean saved = false;
            int retries = 0;
            while (!saved && retries < 10) {
                try {
                    CompetitionLottery lottery = CompetitionLottery.builder()
                            .submissionId(submission.getId())
                            .lotteryNumber(assignedNumber)
                            .build();
                    competitionLotteryRepository.save(lottery);
                    competitionLotteryRepository.flush();
                    saved = true;
                } catch (DataIntegrityViolationException e) {
                    retries++;
                    assignedNumber = ThreadLocalRandom.current().nextInt(1, n + 1);
                    log.warn("Lottery number conflict for submission {}: retry {}/10",
                            submission.getId(), retries);
                }
            }

            if (!saved) {
                throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                        "抽签失败：作品 " + submission.getId() + " 重试10次后仍无法分配号码");
            }
        }

        competition.setStatus(CompetitionStatus.LOTTERY);
        competition = competitionRepository.save(competition);

        Long currentUserId = securityUtils.getCurrentUserId();
        auditLogService.log(currentUserId, "competition", id,
                AuditAction.UPDATE,
                "开始抽签：" + competition.getTitle() + "，共 " + n + " 个作品", null);

        log.info("Competition {} lottery started, {} submissions assigned", id, n);
        return mapToVO(competition);
    }

    @Transactional
    public CompetitionVO startReview(Long id) {
        Competition competition = findCompetitionById(id);

        if (competition.getStatus() != CompetitionStatus.LOTTERY) {
            throw new BusinessException(ErrorCode.COMPETITION_STATUS_ILLEGAL,
                    "只有抽签完成的竞赛才能开始评审，当前状态：" + competition.getStatus());
        }

        competition.setStatus(CompetitionStatus.REVIEWING);
        competition = competitionRepository.save(competition);

        Long currentUserId = securityUtils.getCurrentUserId();
        auditLogService.log(currentUserId, "competition", id,
                AuditAction.UPDATE, "开始评审：" + competition.getTitle(), null);

        log.info("Competition {} review started", id);
        return mapToVO(competition);
    }

    @Transactional
    public CompetitionVO completeCompetition(Long id) {
        Competition competition = findCompetitionById(id);

        if (competition.getStatus() != CompetitionStatus.REVIEWING) {
            throw new BusinessException(ErrorCode.COMPETITION_STATUS_ILLEGAL,
                    "只有评审中的竞赛才能完成，当前状态：" + competition.getStatus());
        }

        competition.setStatus(CompetitionStatus.COMPLETED);
        competition = competitionRepository.save(competition);

        Long currentUserId = securityUtils.getCurrentUserId();
        auditLogService.log(currentUserId, "competition", id,
                AuditAction.UPDATE, "完成竞赛：" + competition.getTitle(), null);

        log.info("Competition {} completed", id);
        return mapToVO(competition);
    }

    public CompetitionDetailVO getCompetitionById(Long id) {
        Competition competition = findCompetitionById(id);
        return mapToDetailVO(competition);
    }

    public PageResponse<CompetitionVO> listCompetitions(CompetitionStatus status,
                                                        int page, int size) {
        String currentUserRole = securityUtils.getCurrentUserRole();
        boolean isAdmin = "ROLE_ADMIN".equals(currentUserRole);

        Page<Competition> competitionPage;
        if (status != null) {
            competitionPage = competitionRepository.findByStatus(status,
                    PageRequest.of(page, size,
                            Sort.by(Sort.Direction.DESC, "createdAt")));
        } else if (isAdmin) {
            competitionPage = competitionRepository.findAll(
                    PageRequest.of(page, size,
                            Sort.by(Sort.Direction.DESC, "createdAt")));
        } else {
            competitionPage = competitionRepository.findByStatusNot(
                    CompetitionStatus.DRAFT,
                    PageRequest.of(page, size,
                            Sort.by(Sort.Direction.DESC, "createdAt")));
        }

        List<CompetitionVO> vos = competitionPage.getContent().stream()
                .map(this::mapToVO)
                .collect(Collectors.toList());

        return PageResponse.<CompetitionVO>builder()
                .content(vos)
                .totalElements(competitionPage.getTotalElements())
                .totalPages(competitionPage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }

    @Transactional
    public List<UserVO> assignJudges(Long competitionId, List<Long> judgeIds) {
        findCompetitionById(competitionId);

        int assignedCount = 0;
        for (Long judgeId : judgeIds) {
            try {
                if (competitionJudgeRepository.existsByCompetitionIdAndJudgeId(
                        competitionId, judgeId)) {
                    log.info("Judge {} already assigned to competition {}",
                            judgeId, competitionId);
                    continue;
                }

                CompetitionJudge judge = CompetitionJudge.builder()
                        .competitionId(competitionId)
                        .judgeId(judgeId)
                        .build();
                competitionJudgeRepository.save(judge);
                competitionJudgeRepository.flush();
                assignedCount++;
            } catch (DataIntegrityViolationException e) {
                log.info("Judge {} already assigned to competition {} (UK)",
                        judgeId, competitionId);
            }
        }

        Long currentUserId = securityUtils.getCurrentUserId();
        auditLogService.log(currentUserId, "competition", competitionId,
                AuditAction.UPDATE, "分配评委：" + assignedCount + "人", null);

        log.info("Competition {} assigned {} judges", competitionId, assignedCount);
        return getJudges(competitionId);
    }

    public List<UserVO> getJudges(Long competitionId) {
        findCompetitionById(competitionId);

        List<CompetitionJudge> judges =
                competitionJudgeRepository.findByCompetitionId(competitionId);
        return judges.stream()
                .map(j -> sysUserRepository.findById(j.getJudgeId())
                        .map(user -> UserVO.builder()
                                .id(user.getId())
                                .username(user.getUsername())
                                .nickname(user.getNickname())
                                .email(user.getEmail())
                                .role(user.getRole().name())
                                .avatar(user.getAvatar())
                                .enabled(user.getEnabled())
                                .createdAt(user.getCreatedAt())
                                .build())
                        .orElse(null))
                .filter(u -> u != null)
                .collect(Collectors.toList());
    }

    private CompetitionVO mapToVO(Competition competition) {
        long submissionCount =
                competitionSubmissionRepository.countByCompetition(competition.getId());
        long judgeCount =
                competitionJudgeRepository.findByCompetitionId(competition.getId()).size();

        return CompetitionVO.builder()
                .id(competition.getId())
                .title(competition.getTitle())
                .description(competition.getDescription())
                .coverUrl(competition.getCoverUrl())
                .startTime(competition.getStartTime() != null
                        ? competition.getStartTime().format(DATE_TIME_FORMATTER) : null)
                .endTime(competition.getEndTime() != null
                        ? competition.getEndTime().format(DATE_TIME_FORMATTER) : null)
                .status(competition.getStatus().name())
                .createdBy(competition.getCreatedBy())
                .submissionCount(submissionCount)
                .judgeCount(judgeCount)
                .createdAt(competition.getCreatedAt())
                .updatedAt(competition.getUpdatedAt())
                .build();
    }

    private CompetitionDetailVO mapToDetailVO(Competition competition) {
        CompetitionVO baseVO = mapToVO(competition);
        boolean hasSubmitted = false;

        Long currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId != null) {
            hasSubmitted = competitionSubmissionRepository
                    .existsByCompetitionIdAndSubmitterId(competition.getId(),
                            currentUserId);
        }

        return CompetitionDetailVO.builder()
                .id(baseVO.getId())
                .title(baseVO.getTitle())
                .description(baseVO.getDescription())
                .coverUrl(baseVO.getCoverUrl())
                .startTime(baseVO.getStartTime())
                .endTime(baseVO.getEndTime())
                .status(baseVO.getStatus())
                .createdBy(baseVO.getCreatedBy())
                .submissionCount(baseVO.getSubmissionCount())
                .judgeCount(baseVO.getJudgeCount())
                .createdAt(baseVO.getCreatedAt())
                .updatedAt(baseVO.getUpdatedAt())
                .hasSubmitted(hasSubmitted)
                .build();
    }

    private Competition findCompetitionById(Long id) {
        return competitionRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMPETITION_NOT_FOUND));
    }

    private LocalDateTime parseDateTime(String dateTimeStr) {
        if (dateTimeStr == null || dateTimeStr.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(dateTimeStr, DATE_TIME_FORMATTER);
        } catch (Exception e) {
            try {
                return LocalDateTime.parse(dateTimeStr);
            } catch (Exception e2) {
                return null;
            }
        }
    }
}
