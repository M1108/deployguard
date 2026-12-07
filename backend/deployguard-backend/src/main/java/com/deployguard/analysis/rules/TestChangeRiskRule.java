package com.deployguard.analysis.rules;
import com.deployguard.analysis.engine.*;
import org.springframework.stereotype.Component;
import java.util.List;
@Component public class TestChangeRiskRule implements RiskRule {
    public String id(){return "TEST_CHANGE";}
    public List<Finding> evaluate(CommitAnalysisInput input){
        boolean production=input.files().stream().anyMatch(f->!isTest(f.path()));
        boolean tests=input.files().stream().anyMatch(f->isTest(f.path()));
        if(!production||tests)return List.of();
        List<String> files=input.files().stream().filter(f->!isTest(f.path())).map(CommitAnalysisInput.ChangedFile::path).distinct().sorted().toList();
        return List.of(new Finding(id(),"NO_TEST_FILES_CHANGED","No test-file changes observed",
                "Production files changed without test files in this commit; this does not mean tests do not exist.",
                "Confirm existing coverage is sufficient or add focused tests.",Severity.MEDIUM,8,files,
                "No changed path matched common test-file conventions."));
    }
    private boolean isTest(String path){return RuleSupport.pathContains(path,"src/test","/test/",".spec.",".test.","__tests__");}
}
