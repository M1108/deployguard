package com.deployguard.analysis.engine;

import org.springframework.stereotype.Component;

import java.util.Collection;

@Component
public class RiskScoreCalculator {
    public int calculate(Collection<Finding> findings) {
        return Math.min(100, findings.stream().mapToInt(Finding::scoreContribution).sum());
    }
}
