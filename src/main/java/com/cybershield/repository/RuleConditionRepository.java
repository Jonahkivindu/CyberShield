package com.cybershield.repository;

import com.cybershield.entity.RuleCondition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RuleConditionRepository extends JpaRepository<RuleCondition, Long> {

    List<RuleCondition> findByRule_IdOrderByConditionGroupAscIdAsc(Long ruleId);

    void deleteByRule_Id(Long ruleId);
}