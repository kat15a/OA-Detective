package com.oadetective.domain;

public enum MistakeCategory {
    LOGIC_ERROR("Logic Errors", "Flawed invariants, incorrect greedy/DP transitions, or wrong conditionals"),
    EDGE_CASE("Edge Cases", "Missing empty/single-element guards, overflow, negative values, or duplicates"),
    TIME_COMPLEXITY("Time Complexity", "Suboptimal nested loops, unmemoized recursion, or O(n) ops inside loops"),
    IMPLEMENTATION_BUG("Implementation Bugs", "Off-by-one bounds, reference equality, infinite loops, or syntax errors"),
    INCOMPLETE_SOLUTION("Incomplete Solutions", "TODO stubs, pass/placeholder returns, or unimplemented branches");

    private final String displayName;
    private final String description;

    MistakeCategory(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }
}
