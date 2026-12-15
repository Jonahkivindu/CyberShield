package com.cybershield.repository;

import com.cybershield.entity.RuleConclusion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RuleConclusionRepository extends JpaRepository<RuleConclusion, Long> {

    List<RuleConclusion> findByRule_Id(Long ruleId);

    void deleteByRule_Id(Long ruleId);
}