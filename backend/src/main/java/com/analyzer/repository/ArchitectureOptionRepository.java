package com.analyzer.repository;

import com.analyzer.entity.ArchitectureOption;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ArchitectureOptionRepository extends JpaRepository<ArchitectureOption, Long> {
    List<ArchitectureOption> findByProjectId(Long projectId);
}
