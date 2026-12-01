package com.oadetective.controller;

import com.oadetective.domain.PlanItemStatus;
import com.oadetective.dto.PracticePlanDto;
import com.oadetective.service.TargetedPracticePlanService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/practice-plan")
public class PracticePlanController {

    private final TargetedPracticePlanService planService;

    public PracticePlanController(TargetedPracticePlanService planService) {
        this.planService = planService;
    }

    @GetMapping
    public PracticePlanDto getPlan(@RequestParam(defaultValue = "1") Long studentId) {
        return planService.getLatestOrGenerate(studentId);
    }

    @PostMapping("/generate")
    public PracticePlanDto generatePlan(@RequestParam(defaultValue = "1") Long studentId) {
        return planService.generateAndSavePlan(studentId);
    }

    public record UpdateStatusRequest(@NotNull PlanItemStatus status) {}

    @PatchMapping("/items/{itemId}")
    public PracticePlanDto.PracticeItemDto updateStatus(
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateStatusRequest req) {
        return planService.updateItemStatus(itemId, req.status());
    }
}
