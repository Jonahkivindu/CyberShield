
package com.cybershield.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "matched_rules")
public class MatchedRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id", nullable = false)
    private Assessment assessment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_id", nullable = false)
    private KnowledgeRule rule;

    @Column(name = "rule_code_snapshot", length = 50)
    private String ruleCodeSnapshot;

    @Column(name = "rule_name_snapshot", length = 150)
    private String ruleNameSnapshot;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    @Column(name = "matched_at")
    private LocalDateTime matchedAt;

    @PrePersist
    protected void onCreate() {
        if (matchedAt == null) {
            matchedAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Assessment getAssessment() { return assessment; }
    public void setAssessment(Assessment assessment) { this.assessment = assessment; }

    public KnowledgeRule getRule() { return rule; }
    public void setRule(KnowledgeRule rule) { this.rule = rule; }

    public String getRuleCodeSnapshot() { return ruleCodeSnapshot; }
    public void setRuleCodeSnapshot(String ruleCodeSnapshot) { this.ruleCodeSnapshot = ruleCodeSnapshot; }

    public String getRuleNameSnapshot() { return ruleNameSnapshot; }
    public void setRuleNameSnapshot(String ruleNameSnapshot) { this.ruleNameSnapshot = ruleNameSnapshot; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }

    public LocalDateTime getMatchedAt() { return matchedAt; }
    public void setMatchedAt(LocalDateTime matchedAt) { this.matchedAt = matchedAt; }
}
