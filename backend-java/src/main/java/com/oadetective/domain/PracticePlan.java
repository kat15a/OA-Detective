package com.oadetective.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "practice_plans")
public class PracticePlan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId = 1L;

    @Column(nullable = false, length = 200)
    private String title;

    @Lob
    @Column(name = "focus_summary", nullable = false, columnDefinition = "TEXT")
    private String focusSummary;

    @Column(name = "total_assessments_analyzed", nullable = false)
    private int totalAssessmentsAnalyzed;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt = Instant.now();

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("priorityRank ASC")
    private List<PracticePlanItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getFocusSummary() { return focusSummary; }
    public void setFocusSummary(String focusSummary) { this.focusSummary = focusSummary; }
    public int getTotalAssessmentsAnalyzed() { return totalAssessmentsAnalyzed; }
    public void setTotalAssessmentsAnalyzed(int totalAssessmentsAnalyzed) { this.totalAssessmentsAnalyzed = totalAssessmentsAnalyzed; }
    public Instant getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(Instant generatedAt) { this.generatedAt = generatedAt; }
    public List<PracticePlanItem> getItems() { return items; }
    public void setItems(List<PracticePlanItem> items) { this.items = items; }
}
