package com.analyzer.repository;

import com.analyzer.entity.Actor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ActorRepository extends JpaRepository<Actor, Long> {
    List<Actor> findByProjectId(Long projectId);
}
