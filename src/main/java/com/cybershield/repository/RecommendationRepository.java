package com.cybershield.repository;

import com.cybershield.entity.Recommendation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RecommendationRepository
        extends JpaRepository<Recommendation, Long> {

    Optional<Recommendation> findByCode(String code);

    List<Recommendation> findByIsActiveTrue();

    List<Recommendation> findAllByOrderByTitleAsc();

    boolean existsByCodeIgnoreCase(String code);
}