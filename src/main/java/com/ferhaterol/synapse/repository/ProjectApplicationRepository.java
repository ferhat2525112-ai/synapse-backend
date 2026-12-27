package com.ferhaterol.synapse.repository;

import com.ferhaterol.synapse.entity.ProjectApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectApplicationRepository extends JpaRepository<ProjectApplication, Long> {
    List<ProjectApplication> findByUserId(Long userId);
    List<ProjectApplication> findByProjectOwnerId(Long ownerId);
}