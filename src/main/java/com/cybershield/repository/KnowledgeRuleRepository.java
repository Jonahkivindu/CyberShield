package com.cybershield.repository;

import com.cybershield.entity.KnowledgeRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface KnowledgeRuleRepository extends JpaRepository<KnowledgeRule, Long> {

    Optional<KnowledgeRule> findByRuleCode(String ruleCode);

    List<KnowledgeRule> findByCategory_IdAndIsActiveTrue(Long categoryId);

    List<KnowledgeRule> findByIsActiveTrueOrderByPriorityDesc();

    @Query("""
        SELECT DISTINCT r
        FROM KnowledgeRule r
        LEFT JOIN FETCH r.category
        LEFT JOIN FETCH r.conditions
        LEFT JOIN FETCH r.conclusions
        LEFT JOIN FETCH r.recommendations
        ORDER BY r.priority DESC, r.createdAt DESC
        """)
    List<KnowledgeRule> findAllRulesWithDetails();
}