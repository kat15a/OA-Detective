package com.oadetective.repository;

import com.oadetective.domain.AssessmentSubmission;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssessmentSubmissionRepository extends JpaRepository<AssessmentSubmission, Long> {
    List<AssessmentSubmission> findByStudentIdOrderBySubmittedAtDesc(Long studentId);
    long countByStudentId(Long studentId);
}
