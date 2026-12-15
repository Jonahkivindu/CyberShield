
package com.cybershield.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "rule_conclusions")
public class RuleConclusion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_id", nullable = false)
    private KnowledgeRule rule;

    @Column(name = "conclusion_type", nullable = false, length = 50)
    private String conclusionType;

    @Column(name = "conclusion_value", nullable = false, columnDefinition = "TEXT")
    private String conclusionValue;

    @Column(name = "risk_level", length = 20)
    private String riskLevel;

    public RuleConclusion() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public KnowledgeRule getRule() { return rule; }
    public void setRule(KnowledgeRule rule) {
        this.rule = rule;
    }

    public String getConclusionType() { return conclusionType; }
    public void setConclusionType(String conclusionType) {
        this.conclusionType = conclusionType;
    }

    public String getConclusionValue() { return conclusionValue; }
    public void setConclusionValue(String conclusionValue) {
        this.conclusionValue = conclusionValue;
    }

    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) {
        this.riskLevel = riskLevel;
    }
}
