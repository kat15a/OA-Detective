package com.oadetective.controller;

import com.oadetective.dto.AnalyzeSubmissionRequest;
import com.oadetective.dto.SubmissionViewDto;
import com.oadetective.service.SubmissionAnalysisService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/submissions")
public class SubmissionController {

    private final SubmissionAnalysisService service;

    public SubmissionController(SubmissionAnalysisService service) {
        this.service = service;
    }

    @GetMapping
    public List<SubmissionViewDto> list(
            @RequestParam(defaultValue = "1") Long studentId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) String verdict) {
        return service.listSubmissions(studentId, category, language, topic, verdict);
    }

    @GetMapping("/{id}")
    public SubmissionViewDto getOne(@PathVariable Long id) {
        return service.getSubmission(id);
    }

    @PostMapping("/analyze")
    @ResponseStatus(HttpStatus.CREATED)
    public SubmissionViewDto analyze(@Valid @RequestBody AnalyzeSubmissionRequest request) {
        return service.submitAndAnalyze(request);
    }

    @PostMapping("/{id}/reanalyze")
    public SubmissionViewDto reanalyze(@PathVariable Long id) {
        return service.reanalyze(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.deleteSubmission(id);
    }
}
