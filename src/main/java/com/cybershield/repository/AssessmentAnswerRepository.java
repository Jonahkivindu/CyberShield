
package com.cybershield.repository;

import com.cybershield.entity.AssessmentAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AssessmentAnswerRepository extends JpaRepository<AssessmentAnswer, Long> {

    List<AssessmentAnswer> findByAssessment_Id(Long assessmentId);
}
