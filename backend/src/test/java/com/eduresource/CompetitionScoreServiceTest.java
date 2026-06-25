package com.eduresource;

import com.eduresource.exception.BusinessException;
import com.eduresource.model.dto.CompetitionScoreRequest;
import com.eduresource.model.entity.Competition;
import com.eduresource.model.entity.CompetitionScore;
import com.eduresource.model.entity.CompetitionSubmission;
import com.eduresource.model.entity.SysUser;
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
import com.eduresource.service.CompetitionScoreService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CompetitionScoreService Unit Tests")
class CompetitionScoreServiceTest {

    @Mock
    private CompetitionScoreRepository competitionScoreRepository;
    @Mock
    private CompetitionSubmissionRepository competitionSubmissionRepository;
    @Mock
    private CompetitionJudgeRepository competitionJudgeRepository;
    @Mock
    private CompetitionRepository competitionRepository;
    @Mock
    private CompetitionLotteryRepository competitionLotteryRepository;
    @Mock
    private SysUserRepository sysUserRepository;
    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private CompetitionScoreService competitionScoreService;

    private Long competitionId;
    private Long judgeId;
    private Long submissionId;

    @BeforeEach
    void setUp() {
        competitionId = 1L;
        judgeId = 100L;
        submissionId = 10L;
    }

    // Helper to create a competition with given status
    private Competition createCompetition(CompetitionStatus status) {
        return Competition.builder()
                .id(competitionId).title("Test Competition")
                .status(status).createdBy(1L).build();
    }

    // Helper to create a submission
    private CompetitionSubmission createSubmission() {
        return CompetitionSubmission.builder()
                .id(submissionId).competitionId(competitionId)
                .submitterId(200L).projectName("Project X").build();
    }

    @Test
    @DisplayName("submitScore should save score when competition is REVIEWING and judge assigned")
    void testSubmitScoreSuccess() {
        Competition competition = createCompetition(CompetitionStatus.REVIEWING);
        CompetitionSubmission submission = createSubmission();
        CompetitionScoreRequest request = CompetitionScoreRequest.builder()
                .submissionId(submissionId).score(BigDecimal.valueOf(85))
                .comment("Great work!").build();

        when(competitionRepository.findById(competitionId)).thenReturn(Optional.of(competition));
        when(competitionJudgeRepository.existsByCompetitionIdAndJudgeId(competitionId, judgeId))
                .thenReturn(true);
        when(competitionSubmissionRepository.findById(submissionId))
                .thenReturn(Optional.of(submission));
        when(competitionScoreRepository.findBySubmissionIdAndJudgeId(submissionId, judgeId))
                .thenReturn(Optional.empty());

        CompetitionScore savedScore = CompetitionScore.builder()
                .id(1L).submissionId(submissionId).judgeId(judgeId)
                .score(BigDecimal.valueOf(85.00)).comment("Great work!").build();
        when(competitionScoreRepository.save(any(CompetitionScore.class)))
                .thenReturn(savedScore);

        SysUser judge = SysUser.builder().id(judgeId).username("judge1")
                .nickname("Judge One").build();
        when(sysUserRepository.findById(judgeId)).thenReturn(Optional.of(judge));

        CompetitionScoreVO result = competitionScoreService.submitScore(competitionId, request, judgeId);

        assertNotNull(result);
        assertEquals(BigDecimal.valueOf(85.00).setScale(2), result.getScore());
        assertEquals("Judge One", result.getJudgeName());
        assertEquals(submissionId, result.getSubmissionId());

        verify(competitionScoreRepository).save(any(CompetitionScore.class));
    }

    @Test
    @DisplayName("submitScore should throw BusinessException(6005) when score is 150")
    void testSubmitScoreOutOfRange_High() {
        Competition competition = createCompetition(CompetitionStatus.REVIEWING);
        CompetitionScoreRequest request = CompetitionScoreRequest.builder()
                .submissionId(submissionId).score(BigDecimal.valueOf(150))
                .build();

        when(competitionRepository.findById(competitionId)).thenReturn(Optional.of(competition));
        when(competitionJudgeRepository.existsByCompetitionIdAndJudgeId(competitionId, judgeId))
                .thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> competitionScoreService.submitScore(competitionId, request, judgeId));
        assertEquals(6005, ex.getCode());

        verify(competitionScoreRepository, never()).save(any());
    }

    @Test
    @DisplayName("submitScore should throw BusinessException(6005) when score is -10")
    void testSubmitScoreOutOfRange_Negative() {
        Competition competition = createCompetition(CompetitionStatus.REVIEWING);
        CompetitionScoreRequest request = CompetitionScoreRequest.builder()
                .submissionId(submissionId).score(BigDecimal.valueOf(-10))
                .build();

        when(competitionRepository.findById(competitionId)).thenReturn(Optional.of(competition));
        when(competitionJudgeRepository.existsByCompetitionIdAndJudgeId(competitionId, judgeId))
                .thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> competitionScoreService.submitScore(competitionId, request, judgeId));
        assertEquals(6005, ex.getCode());
    }

    // ---- calculateAverageScore Tests ----

    @Test
    @DisplayName("calculateAverageScore: empty list → 0.00")
    void testCalculateAverageNoScores() {
        BigDecimal avg = competitionScoreService.calculateAverageScore(Collections.emptyList());
        assertEquals(0, BigDecimal.valueOf(0.00).compareTo(avg));
    }

    @Test
    @DisplayName("calculateAverageScore: one score 85 → 85.00")
    void testCalculateAverageOneScore() {
        List<CompetitionScore> scores = Collections.singletonList(
                CompetitionScore.builder().score(BigDecimal.valueOf(85)).build());

        BigDecimal avg = competitionScoreService.calculateAverageScore(scores);
        assertEquals(0, BigDecimal.valueOf(85.00).compareTo(avg));
    }

    @Test
    @DisplayName("calculateAverageScore: 85, 90 → 87.50")
    void testCalculateAverageTwoScores() {
        List<CompetitionScore> scores = Arrays.asList(
                CompetitionScore.builder().score(BigDecimal.valueOf(85)).build(),
                CompetitionScore.builder().score(BigDecimal.valueOf(90)).build());

        BigDecimal avg = competitionScoreService.calculateAverageScore(scores);
        assertEquals(0, BigDecimal.valueOf(87.50).compareTo(avg));
    }

    @Test
    @DisplayName("calculateAverageScore: 70, 85, 90, 95 → remove high/low, avg=87.50")
    void testCalculateAverageThreeOrMore() {
        List<CompetitionScore> scores = Arrays.asList(
                CompetitionScore.builder().score(BigDecimal.valueOf(70)).build(),
                CompetitionScore.builder().score(BigDecimal.valueOf(85)).build(),
                CompetitionScore.builder().score(BigDecimal.valueOf(90)).build(),
                CompetitionScore.builder().score(BigDecimal.valueOf(95)).build());

        BigDecimal avg = competitionScoreService.calculateAverageScore(scores);
        // Remove 70 (min) and 95 (max), average 85+90=175/2=87.50
        assertEquals(0, BigDecimal.valueOf(87.50).compareTo(avg));
    }

    @Test
    @DisplayName("calculateAverageScore: all same scores")
    void testCalculateAverageAllSame() {
        List<CompetitionScore> scores = Arrays.asList(
                CompetitionScore.builder().score(BigDecimal.valueOf(80)).build(),
                CompetitionScore.builder().score(BigDecimal.valueOf(80)).build(),
                CompetitionScore.builder().score(BigDecimal.valueOf(80)).build());

        BigDecimal avg = competitionScoreService.calculateAverageScore(scores);
        assertEquals(0, BigDecimal.valueOf(80.00).compareTo(avg));
    }

    // ---- getRankings Tests ----

    @Test
    @DisplayName("getRankings should return sorted by average desc")
    void testGetRankings() {
        Competition competition = createCompetition(CompetitionStatus.COMPLETED);
        when(competitionRepository.findById(competitionId)).thenReturn(Optional.of(competition));

        // Submission 1: avg 90
        CompetitionSubmission sub1 = CompetitionSubmission.builder()
                .id(1L).competitionId(competitionId).projectName("Project A").build();
        // Submission 2: avg 85
        CompetitionSubmission sub2 = CompetitionSubmission.builder()
                .id(2L).competitionId(competitionId).projectName("Project B").build();

        when(competitionSubmissionRepository.findByCompetitionId(competitionId))
                .thenReturn(Arrays.asList(sub1, sub2));

        // Scores for sub1: 90, 95, 85 (remove 85,95 → avg 90)
        List<CompetitionScore> scores1 = Arrays.asList(
                CompetitionScore.builder().score(BigDecimal.valueOf(90)).build(),
                CompetitionScore.builder().score(BigDecimal.valueOf(95)).build(),
                CompetitionScore.builder().score(BigDecimal.valueOf(85)).build());

        // Scores for sub2: 80, 85, 90 (remove 80,90 → avg 85)
        List<CompetitionScore> scores2 = Arrays.asList(
                CompetitionScore.builder().score(BigDecimal.valueOf(80)).build(),
                CompetitionScore.builder().score(BigDecimal.valueOf(85)).build(),
                CompetitionScore.builder().score(BigDecimal.valueOf(90)).build());

        when(competitionScoreRepository.findBySubmissionId(1L)).thenReturn(scores1);
        when(competitionScoreRepository.findBySubmissionId(2L)).thenReturn(scores2);
        when(competitionLotteryRepository.findBySubmissionId(1L)).thenReturn(Optional.empty());
        when(competitionLotteryRepository.findBySubmissionId(2L)).thenReturn(Optional.empty());

        List<CompetitionRankingVO> rankings = competitionScoreService.getRankings(competitionId);

        assertEquals(2, rankings.size());
        // Project A should be first (avg 90 > 85)
        assertEquals("Project A", rankings.get(0).getProjectName());
        assertEquals(0, BigDecimal.valueOf(90.00).compareTo(rankings.get(0).getAverageScore()));
        assertEquals("Project B", rankings.get(1).getProjectName());
        assertEquals(0, BigDecimal.valueOf(85.00).compareTo(rankings.get(1).getAverageScore()));
        assertEquals(3, rankings.get(0).getJudgeCount());
        assertEquals(3, rankings.get(1).getJudgeCount());
    }
}
