
package com.cybershield.repository;

import com.cybershield.entity.MatchedRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MatchedRuleRepository extends JpaRepository<MatchedRule, Long> {

    List<MatchedRule> findByAssessment_Id(Long assessmentId);
}
