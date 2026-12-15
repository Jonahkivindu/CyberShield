package com.cybershield.repository;

import com.cybershield.entity.ThreatCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ThreatCategoryRepository extends JpaRepository<ThreatCategory, Long> {

    Optional<ThreatCategory> findByCode(String code);

    List<ThreatCategory> findByIsActiveTrue();

    List<ThreatCategory> findAllByOrderByNameAsc();

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByNameIgnoreCase(String name);
}