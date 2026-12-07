package com.deployguard.analysis.rules;
import com.deployguard.analysis.engine.*;
import org.springframework.stereotype.Component;
import java.util.List;
@Component public class DatabaseChangeRiskRule implements RiskRule {
    public String id(){ return "DATABASE_CHANGE"; }
    public List<Finding> evaluate(CommitAnalysisInput input){
        List<String> files=input.files().stream().map(CommitAnalysisInput.ChangedFile::path)
                .filter(p->RuleSupport.pathContains(p,"db/migration","migration","schema.sql",".ddl"))
                .distinct().sorted().toList();
        return files.isEmpty()?List.of():List.of(new Finding(id(),"SCHEMA_CHANGE","Database change detected",
                "Database migration or schema files changed.","Review backward compatibility, rollback, locking, and data migration safety.",
                Severity.MEDIUM,12,files,"Matched database migration paths."));
    }
}
