package com.analyzer.repository;

import com.analyzer.entity.Diagram;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DiagramRepository extends JpaRepository<Diagram, Long> {
    List<Diagram> findByProjectId(Long projectId);
    List<Diagram> findByProjectIdAndDiagramType(Long projectId, String diagramType);
}
