
package com.cybershield.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "assessments")
public class Assessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private ThreatCategory category;

    @Column(name = "assessment_code", nullable = false, unique = true, length = 60)
    private String assessmentCode;

    @Column(length = 30)
    private String status = "IN_PROGRESS";

    @Column(name = "overall_risk_level", length = 20)
    private String overallRiskLevel;

    @Column(columnDefinition = "TEXT")
    private String summary;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "ai_provider", length = 50)
    private String aiProvider;

    @Column(name = "ai_model", length = 100)
    private String aiModel;

    @Column(name = "ai_fallback_used")
    private Boolean aiFallbackUsed;

    @Column(name = "ai_summary", columnDefinition = "TEXT")
    private String aiSummary;

    @Column(name = "ai_risk_explanation", columnDefinition = "TEXT")
    private String aiRiskExplanation;

    @Column(name = "ai_action_plan", columnDefinition = "TEXT")
    private String aiActionPlan;

    @Column(name = "ai_preventive_tips", columnDefinition = "TEXT")
    private String aiPreventiveTips;

    @Column(name = "ai_generated_at")
    private LocalDateTime aiGeneratedAt;

    @OneToMany(mappedBy = "assessment", fetch = FetchType.LAZY)
    private Set<AssessmentAnswer> answers = new HashSet<>();

    @OneToMany(mappedBy = "assessment", fetch = FetchType.LAZY)
    private Set<AssessmentFinding> findings = new HashSet<>();

    @OneToMany(mappedBy = "assessment", fetch = FetchType.LAZY)
    private Set<MatchedRule> matchedRules = new HashSet<>();

    @PrePersist
    protected void onCreate() {
        if (startedAt == null) {
            startedAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public ThreatCategory getCategory() { return category; }
    public void setCategory(ThreatCategory category) { this.category = category; }

    public String getAssessmentCode() { return assessmentCode; }
    public void setAssessmentCode(String assessmentCode) { this.assessmentCode = assessmentCode; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getOverallRiskLevel() { return overallRiskLevel; }
    public void setOverallRiskLevel(String overallRiskLevel) { this.overallRiskLevel = overallRiskLevel; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public Set<AssessmentAnswer> getAnswers() { return answers; }
    public void setAnswers(Set<AssessmentAnswer> answers) { this.answers = answers; }

    public Set<AssessmentFinding> getFindings() { return findings; }
    public void setFindings(Set<AssessmentFinding> findings) { this.findings = findings; }

    public Set<MatchedRule> getMatchedRules() { return matchedRules; }
    public void setMatchedRules(Set<MatchedRule> matchedRules) { this.matchedRules = matchedRules; }

    public String getAiProvider() { return aiProvider; }
    public void setAiProvider(String aiProvider) { this.aiProvider = aiProvider; }

    public String getAiModel() { return aiModel; }
    public void setAiModel(String aiModel) { this.aiModel = aiModel; }

    public Boolean getAiFallbackUsed() { return aiFallbackUsed; }
    public void setAiFallbackUsed(Boolean aiFallbackUsed) { this.aiFallbackUsed = aiFallbackUsed; }

    public String getAiSummary() { return aiSummary; }
    public void setAiSummary(String aiSummary) { this.aiSummary = aiSummary; }

    public String getAiRiskExplanation() { return aiRiskExplanation; }
    public void setAiRiskExplanation(String aiRiskExplanation) { this.aiRiskExplanation = aiRiskExplanation; }

    public String getAiActionPlan() { return aiActionPlan; }
    public void setAiActionPlan(String aiActionPlan) { this.aiActionPlan = aiActionPlan; }

    public String getAiPreventiveTips() { return aiPreventiveTips; }
    public void setAiPreventiveTips(String aiPreventiveTips) { this.aiPreventiveTips = aiPreventiveTips; }

    public LocalDateTime getAiGeneratedAt() { return aiGeneratedAt; }
    public void setAiGeneratedAt(LocalDateTime aiGeneratedAt) { this.aiGeneratedAt = aiGeneratedAt; }
}
