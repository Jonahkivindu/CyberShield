
package com.cybershield.repository;

import com.cybershield.entity.Assessment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {

    Optional<Assessment> findByAssessmentCode(String assessmentCode);

    List<Assessment> findByUser_IdOrderByStartedAtDesc(Long userId);

    Optional<Assessment> findByIdAndUser_Id(Long id, Long userId);

    // Admin: retrieve all assessments, newest first.
    List<Assessment> findAllByOrderByStartedAtDesc();

    @Query("SELECT COUNT(a) FROM Assessment a WHERE UPPER(a.overallRiskLevel) IN :levels")
    long countByRiskLevels(@Param("levels") Collection<String> levels);
}
