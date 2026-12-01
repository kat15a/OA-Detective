package com.oadetective.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "practice_plan_items")
public class PracticePlanItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    private PracticePlan plan;

    @Enumerated(EnumType.STRING)
    @Column(name = "weakness_category", nullable = false, length = 32)
    private MistakeCategory weaknessCategory;

    @Column(nullable = false, length = 80)
    private String topic;

    @Column(name = "priority_rank", nullable = false)
    private int priorityRank;

    @Column(name = "recurrence_count", nullable = false)
    private int recurrenceCount;

    @Column(name = "priority_score", nullable = false)
    private double priorityScore;

    @Column(name = "drill_title", nullable = false, length = 200)
    private String drillTitle;

    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    private String rationale;

    @Lob
    @Column(name = "checklist_json", nullable = false, columnDefinition = "TEXT")
    private String checklistJson;

    @Lob
    @Column(name = "recommended_problems_json", nullable = false, columnDefinition = "TEXT")
    private String recommendedProblemsJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private PlanItemStatus status = PlanItemStatus.PENDING;

    @Column(name = "completed_at")
    private Instant completedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public PracticePlan getPlan() { return plan; }
    public void setPlan(PracticePlan plan) { this.plan = plan; }
    public MistakeCategory getWeaknessCategory() { return weaknessCategory; }
    public void setWeaknessCategory(MistakeCategory weaknessCategory) { this.weaknessCategory = weaknessCategory; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public int getPriorityRank() { return priorityRank; }
    public void setPriorityRank(int priorityRank) { this.priorityRank = priorityRank; }
    public int getRecurrenceCount() { return recurrenceCount; }
    public void setRecurrenceCount(int recurrenceCount) { this.recurrenceCount = recurrenceCount; }
    public double getPriorityScore() { return priorityScore; }
    public void setPriorityScore(double priorityScore) { this.priorityScore = priorityScore; }
    public String getDrillTitle() { return drillTitle; }
    public void setDrillTitle(String drillTitle) { this.drillTitle = drillTitle; }
    public String getRationale() { return rationale; }
    public void setRationale(String rationale) { this.rationale = rationale; }
    public String getChecklistJson() { return checklistJson; }
    public void setChecklistJson(String checklistJson) { this.checklistJson = checklistJson; }
    public String getRecommendedProblemsJson() { return recommendedProblemsJson; }
    public void setRecommendedProblemsJson(String recommendedProblemsJson) { this.recommendedProblemsJson = recommendedProblemsJson; }
    public PlanItemStatus getStatus() { return status; }
    public void setStatus(PlanItemStatus status) { this.status = status; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}
