
package com.cybershield.service;

import com.cybershield.repository.AssessmentRepository;
import com.cybershield.repository.KnowledgeRuleRepository;
import com.cybershield.repository.UserRepository;
import com.cybershield.entity.Assessment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
public class AdminDashboardService {

    private final UserRepository userRepository;
    private final AssessmentRepository assessmentRepository;
    private final KnowledgeRuleRepository knowledgeRuleRepository;

    public AdminDashboardService(
            UserRepository userRepository,
            AssessmentRepository assessmentRepository,
            KnowledgeRuleRepository knowledgeRuleRepository) {

        this.userRepository = userRepository;
        this.assessmentRepository = assessmentRepository;
        this.knowledgeRuleRepository = knowledgeRuleRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getStatistics() {

        long totalUsers = userRepository.count();
        long totalAssessments = assessmentRepository.count();
        long totalRules = knowledgeRuleRepository.count();

        long highRiskAssessments = assessmentRepository.findAll()
                .stream()
                .map(Assessment::getOverallRiskLevel)
                .filter(risk -> risk != null)
                .filter(risk ->
                        "HIGH".equalsIgnoreCase(String.valueOf(risk))
                        || "CRITICAL".equalsIgnoreCase(String.valueOf(risk)))
                .count();

        Map<String, Object> statistics = new HashMap<>();

        statistics.put("totalUsers", totalUsers);
        statistics.put("totalAssessments", totalAssessments);
        statistics.put("highRiskAssessments", highRiskAssessments);
        statistics.put("totalRules", totalRules);

        return statistics;
    }
}
