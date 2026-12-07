package com.deployguard.analysis.web;

import com.deployguard.analysis.engine.RiskLevel;
import com.deployguard.analysis.service.AnalysisService;
import com.deployguard.github.web.PagedResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequestMapping("/api/v1")
public class AnalysisController {
    private final AnalysisService service;
    public AnalysisController(AnalysisService service){this.service=service;}

    @PostMapping("/analyses")
    ResponseEntity<AnalysisResponse> analyze(@Valid @RequestBody AnalysisRequest request){
        var result=service.execute(request);
        return result.reusedExisting()?ResponseEntity.ok(result.response()):ResponseEntity.status(201).body(result.response());
    }
    @GetMapping("/analyses/{id}") AnalysisResponse get(@PathVariable @Min(1) long id){return service.get(id);}
    @GetMapping("/analyses")
    PagedResponse<AnalysisSummaryResponse> history(@RequestParam(required=false) RiskLevel riskLevel,
                                                   @RequestParam(defaultValue="0") @Min(0) int page,
                                                   @RequestParam(defaultValue="20") @Min(1) @Max(100) int size){
        return service.history(null,riskLevel,page,size);
    }
    @GetMapping("/repositories/{repositoryId}/analyses")
    PagedResponse<AnalysisSummaryResponse> repositoryHistory(@PathVariable @Min(1) long repositoryId,
                                                             @RequestParam(required=false) RiskLevel riskLevel,
                                                             @RequestParam(defaultValue="0") @Min(0) int page,
                                                             @RequestParam(defaultValue="20") @Min(1) @Max(100) int size){
        return service.history(repositoryId,riskLevel,page,size);
    }
    @PostMapping("/analyses/{id}/re-run")
    ResponseEntity<AnalysisResponse> rerun(@PathVariable @Min(1) long id){return ResponseEntity.status(201).body(service.rerun(id));}
    @GetMapping("/analytics/summary") AnalyticsSummaryResponse summary(){return service.summary();}
}
