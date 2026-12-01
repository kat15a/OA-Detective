package com.oadetective;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class OaDetectiveBackendTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void dashboardReturnsSeededWeaknessAnalytics() throws Exception {
        mockMvc.perform(get("/api/dashboard").param("studentId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentName").value("Alex Rivera"))
                .andExpect(jsonPath("$.totalSubmissions", greaterThanOrEqualTo(8)))
                .andExpect(jsonPath("$.categoryBreakdown", hasSize(5)))
                .andExpect(jsonPath("$.topicMatrix", not(empty())))
                .andExpect(jsonPath("$.passRateTrend", not(empty())));
    }

    @Test
    void submitAndAnalyzeClassifiesSubmissionAndUpdatesPracticePlan() throws Exception {
        String payload = """
                {
                  "studentId": 1,
                  "title": "Two Sum Pairs",
                  "companyTag": "Stripe OA",
                  "platform": "HackerRank",
                  "topic": "Hashing",
                  "difficulty": "EASY",
                  "language": "PYTHON",
                  "problemStatement": "Find two indices that sum to target.",
                  "constraintsText": "1 <= nums.length <= 10^5",
                  "expectedComplexity": "O(n)",
                  "submittedCode": "def two_sum(nums, target):\\n    for i in range(len(nums)):\\n        for j in range(i + 1, len(nums)):\\n            if nums[i] + nums[j] == target:\\n                return [i, j]\\n    return []",
                  "verdict": "TIME_LIMIT_EXCEEDED",
                  "passedTests": 6,
                  "totalTests": 15,
                  "runtimeMs": 2100
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/submissions/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Two Sum Pairs"))
                .andExpect(jsonPath("$.analysis.primaryCategory").value("TIME_COMPLEXITY"))
                .andReturn();

        JsonNode created = objectMapper.readTree(result.getResponse().getContentAsString());
        long createdId = created.get("id").asLong();

        mockMvc.perform(get("/api/practice-plan").param("studentId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", not(empty())))
                .andExpect(jsonPath("$.items[0].weaknessCategory").value("TIME_COMPLEXITY"));

        // Clean up test submission
        mockMvc.perform(delete("/api/submissions/" + createdId))
                .andExpect(status().isNoContent());
    }

    @Test
    void practicePlanItemStatusCanBeUpdated() throws Exception {
        MvcResult planRes = mockMvc.perform(get("/api/practice-plan").param("studentId", "1"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode planJson = objectMapper.readTree(planRes.getResponse().getContentAsString());
        long itemId = planJson.get("items").get(0).get("id").asLong();

        mockMvc.perform(patch("/api/practice-plan/items/" + itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }
}
