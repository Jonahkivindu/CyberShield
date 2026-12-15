
package com.cybershield.service;

import com.cybershield.dto.AdminAssessmentResponse;
import com.cybershield.dto.AdminAssessmentSummaryResponse;
import com.cybershield.entity.Assessment;
import com.cybershield.entity.AssessmentAnswer;
import com.cybershield.entity.AssessmentFinding;
import com.cybershield.entity.MatchedRule;
import com.cybershield.repository.AssessmentRepository;
import com.cybershield.repository.AssessmentAnswerRepository;
import com.cybershield.repository.AssessmentFindingRepository;
import com.cybershield.repository.MatchedRuleRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class AssessmentMonitoringService {

    private final AssessmentRepository assessmentRepository;
    private final AssessmentAnswerRepository answerRepository;
    private final AssessmentFindingRepository findingRepository;
    private final MatchedRuleRepository matchedRuleRepository;

    public AssessmentMonitoringService(
            AssessmentRepository assessmentRepository,
            AssessmentAnswerRepository answerRepository,
            AssessmentFindingRepository findingRepository,
            MatchedRuleRepository matchedRuleRepository) {

        this.assessmentRepository = assessmentRepository;
        this.answerRepository = answerRepository;
        this.findingRepository = findingRepository;
        this.matchedRuleRepository = matchedRuleRepository;
    }

    @Transactional(readOnly = true)
    public List<AdminAssessmentResponse> getAllAssessments(
            String search,
            String category,
            String riskLevel,
            String status) {

        return assessmentRepository.findAllByOrderByStartedAtDesc()
                .stream()
                .filter(a -> matchesSearch(a, search))
                .filter(a -> matches(a.getCategory().getName(), category))
                .filter(a -> matches(a.getOverallRiskLevel(), riskLevel))
                .filter(a -> matches(a.getStatus(), status))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminAssessmentResponse getAssessmentDetails(Long id) {

        Assessment assessment = assessmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Assessment not found."
                ));

        return toResponse(assessment);
    }

    @Transactional(readOnly = true)
    public AdminAssessmentSummaryResponse getSummary() {

        List<Assessment> assessments =
                assessmentRepository.findAllByOrderByStartedAtDesc();

        long total = assessments.size();

        long completed = assessments.stream()
                .filter(a -> "COMPLETED".equalsIgnoreCase(a.getStatus()))
                .count();

        long inProgress = assessments.stream()
                .filter(a -> "IN_PROGRESS".equalsIgnoreCase(a.getStatus()))
                .count();

        long high = assessments.stream()
                .filter(a -> "HIGH".equalsIgnoreCase(a.getOverallRiskLevel()))
                .count();

        long critical = assessments.stream()
                .filter(a -> "CRITICAL".equalsIgnoreCase(a.getOverallRiskLevel()))
                .count();

        return new AdminAssessmentSummaryResponse(
                total,
                completed,
                inProgress,
                high,
                critical
        );
    }

    private boolean matchesSearch(Assessment assessment, String search) {

        if (search == null || search.isBlank()) {
            return true;
        }

        String term = search.toLowerCase(Locale.ROOT);

        String fullName = assessment.getUser().getFirstName()
                + " " + assessment.getUser().getLastName();

        return contains(assessment.getAssessmentCode(), term)
                || contains(fullName, term)
                || contains(assessment.getUser().getEmail(), term);
    }

    private boolean contains(String value, String term) {
        return value != null
                && value.toLowerCase(Locale.ROOT).contains(term);
    }

    private boolean matches(String actual, String filter) {
        return filter == null
                || filter.isBlank()
                || (actual != null && actual.equalsIgnoreCase(filter));
    }

    private AdminAssessmentResponse toResponse(Assessment assessment) {

        List<AdminAssessmentResponse.AnswerItem> answers =
                answerRepository.findByAssessment_Id(assessment.getId())
                        .stream()
                        .map(this::toAnswerItem)
                        .toList();

        List<AdminAssessmentResponse.FindingItem> findings =
                findingRepository.findByAssessment_Id(assessment.getId())
                        .stream()
                        .map(this::toFindingItem)
                        .toList();

        List<AdminAssessmentResponse.MatchedRuleItem> matchedRules =
                matchedRuleRepository.findByAssessment_Id(assessment.getId())
                        .stream()
                        .map(this::toMatchedRuleItem)
                        .toList();

        String userName = assessment.getUser().getFirstName()
                + " " + assessment.getUser().getLastName();

        return new AdminAssessmentResponse(
                assessment.getId(),
                assessment.getAssessmentCode(),
                userName,
                assessment.getUser().getEmail(),
                assessment.getCategory().getName(),
                assessment.getCategory().getCode(),
                assessment.getStatus(),
                assessment.getOverallRiskLevel(),
                assessment.getSummary(),
                assessment.getStartedAt(),
                assessment.getCompletedAt(),
                answers,
                findings,
                matchedRules
        );
    }

    private AdminAssessmentResponse.AnswerItem toAnswerItem(
            AssessmentAnswer answer) {

        return new AdminAssessmentResponse.AnswerItem(
                answer.getId(),
                answer.getFactKey(),
                answer.getAnswerValue(),
                answer.getDataType()
        );
    }

    private AdminAssessmentResponse.FindingItem toFindingItem(
            AssessmentFinding finding) {

        return new AdminAssessmentResponse.FindingItem(
                finding.getId(),
                finding.getFindingCode(),
                finding.getTitle(),
                finding.getDescription(),
                finding.getRiskLevel(),
                finding.getCategory().getName(),
                finding.getCreatedAt()
        );
    }

    private AdminAssessmentResponse.MatchedRuleItem toMatchedRuleItem(
            MatchedRule matchedRule) {

        return new AdminAssessmentResponse.MatchedRuleItem(
                matchedRule.getId(),
                matchedRule.getRuleCodeSnapshot(),
                matchedRule.getRuleNameSnapshot(),
                matchedRule.getExplanation(),
                matchedRule.getMatchedAt()
        );
    }
}
