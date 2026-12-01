package com.oadetective.repository;

import com.oadetective.domain.PracticePlanItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PracticePlanItemRepository extends JpaRepository<PracticePlanItem, Long> {
}
