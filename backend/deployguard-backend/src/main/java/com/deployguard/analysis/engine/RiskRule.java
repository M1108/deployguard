package com.deployguard.analysis.engine;

import java.util.List;

public interface RiskRule {
    String id();
    List<Finding> evaluate(CommitAnalysisInput input);
}
