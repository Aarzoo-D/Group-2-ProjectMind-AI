package com.analyzer.repository;

import com.analyzer.entity.Insight;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface InsightRepository extends JpaRepository<Insight, Long> {
    Optional<Insight> findByProjectId(Long projectId);
}
