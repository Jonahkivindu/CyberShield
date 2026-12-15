
package com.cybershield.repository;

import com.cybershield.entity.AssessmentFinding;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AssessmentFindingRepository extends JpaRepository<AssessmentFinding, Long> {

    List<AssessmentFinding> findByAssessment_Id(Long assessmentId);
}
