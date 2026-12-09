package com.analyzer.repository;

import com.analyzer.entity.UseCase;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UseCaseRepository extends JpaRepository<UseCase, Long> {
    List<UseCase> findByProjectId(Long projectId);
}
