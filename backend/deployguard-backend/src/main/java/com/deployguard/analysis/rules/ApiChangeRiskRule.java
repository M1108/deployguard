package com.deployguard.analysis.rules;
import com.deployguard.analysis.engine.*;
import org.springframework.stereotype.Component;
import java.util.List;
@Component public class ApiChangeRiskRule implements RiskRule {
    public String id(){return "API_CHANGE";}
    public List<Finding> evaluate(CommitAnalysisInput input){
        List<String> files=input.files().stream().filter(f->RuleSupport.pathContains(f.path(),"controller","/api/","openapi","swagger"))
                .map(CommitAnalysisInput.ChangedFile::path).distinct().sorted().toList();
        return files.isEmpty()?List.of():List.of(new Finding(id(),"PUBLIC_API_CHANGE","API surface changed",
                "Files associated with HTTP API contracts changed.","Verify compatibility, authorization, validation, and API documentation.",
                Severity.MEDIUM,10,files,"Matched API/controller paths."));
    }
}
