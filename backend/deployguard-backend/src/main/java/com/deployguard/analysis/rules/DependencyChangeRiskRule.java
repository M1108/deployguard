package com.deployguard.analysis.rules;
import com.deployguard.analysis.engine.*;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Set;
@Component public class DependencyChangeRiskRule implements RiskRule {
    private static final Set<String> NAMES=Set.of("pom.xml","package.json","package-lock.json","yarn.lock","gradle.build","build.gradle","requirements.txt","go.mod");
    public String id(){return "DEPENDENCY_CHANGE";}
    public List<Finding> evaluate(CommitAnalysisInput input){
        List<String> files=input.files().stream().map(CommitAnalysisInput.ChangedFile::path)
                .filter(p->NAMES.contains(p.substring(p.lastIndexOf('/')+1).toLowerCase())).distinct().sorted().toList();
        return files.isEmpty()?List.of():List.of(new Finding(id(),"DEPENDENCY_MANIFEST_CHANGE","Dependencies changed",
                "A dependency manifest or lock file changed.","Review provenance, vulnerabilities, licenses, and lock-file consistency.",
                Severity.MEDIUM,10,files,"Matched dependency manifest paths."));
    }
}
