package com.deployguard.analysis.engine;

public enum RiskLevel {
    LOW, MEDIUM, HIGH, CRITICAL;

    public static RiskLevel fromScore(int score) {
        if (score < 20) return LOW;
        if (score < 40) return MEDIUM;
        if (score < 70) return HIGH;
        return CRITICAL;
    }
}
