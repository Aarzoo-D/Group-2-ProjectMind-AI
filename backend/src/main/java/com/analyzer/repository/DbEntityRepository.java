package com.analyzer.repository;

import com.analyzer.entity.DbEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DbEntityRepository extends JpaRepository<DbEntity, Long> {
    List<DbEntity> findByProjectId(Long projectId);
}
