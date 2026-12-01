package com.oadetective.repository;

import com.oadetective.domain.PracticePlan;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PracticePlanRepository extends JpaRepository<PracticePlan, Long> {
    Optional<PracticePlan> findTopByStudentIdOrderByGeneratedAtDesc(Long studentId);
    void deleteByStudentId(Long studentId);
}
