package com.legalai.controller;

import com.legalai.dto.AnalysisResultResponse;
import com.legalai.dto.CaseInputRequest;
import com.legalai.service.AnalysisService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/analysis")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class LegalAnalysisController {

    private final AnalysisService analysisService;

    @PostMapping("/submit")
    public ResponseEntity<Map<String, String>> submitAnalysis(@Valid @RequestBody CaseInputRequest request) {
        String analysisId = analysisService.submitAnalysis(request);
        return ResponseEntity.ok(Map.of(
                "analysisId", analysisId,
                "message", "Case analysis submitted, processing..."
        ));
    }

    @GetMapping("/{analysisId}")
    public ResponseEntity<AnalysisResultResponse> getResult(@PathVariable String analysisId) {
        return ResponseEntity.ok(analysisService.getResult(analysisId));
    }

    @GetMapping("/list")
    public ResponseEntity<List<AnalysisResultResponse>> listAnalyses() {
        return ResponseEntity.ok(analysisService.listAnalyses());
    }
}
