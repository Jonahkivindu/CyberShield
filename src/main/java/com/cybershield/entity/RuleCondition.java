
package com.cybershield.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "rule_conditions")
public class RuleCondition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_id", nullable = false)
    private KnowledgeRule rule;

    @Column(name = "condition_group", nullable = false)
    private Integer conditionGroup = 1;

    @Column(name = "fact_key", nullable = false, length = 100)
    private String factKey;

    @Column(nullable = false, length = 30)
    private String operator;

    @Column(name = "expected_value", nullable = false, columnDefinition = "TEXT")
    private String expectedValue;

    public RuleCondition() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public KnowledgeRule getRule() { return rule; }
    public void setRule(KnowledgeRule rule) {
        this.rule = rule;
    }

    public Integer getConditionGroup() { return conditionGroup; }
    public void setConditionGroup(Integer conditionGroup) {
        this.conditionGroup = conditionGroup;
    }

    public String getFactKey() { return factKey; }
    public void setFactKey(String factKey) {
        this.factKey = factKey;
    }

    public String getOperator() { return operator; }
    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getExpectedValue() { return expectedValue; }
    public void setExpectedValue(String expectedValue) {
        this.expectedValue = expectedValue;
    }
}
