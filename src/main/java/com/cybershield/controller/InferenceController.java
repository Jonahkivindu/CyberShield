package com.cybershield.controller;

import com.cybershield.service.inference.InferenceEngine;
import com.cybershield.service.inference.InferenceResult;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/inference")
public class InferenceController {

    private final InferenceEngine inferenceEngine;

    public InferenceController(InferenceEngine inferenceEngine) {
        this.inferenceEngine = inferenceEngine;
    }

    @PostMapping("/evaluate")
    public ResponseEntity<InferenceResult> evaluateFacts(
            @RequestBody Map<String, Object> facts) {

        if (facts == null || facts.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        InferenceResult result = inferenceEngine.evaluate(facts);

        return ResponseEntity.ok(result);
    }
}