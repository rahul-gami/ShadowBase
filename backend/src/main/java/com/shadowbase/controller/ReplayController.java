package com.shadowbase.controller;

import com.shadowbase.model.ReplayEvent;
import com.shadowbase.model.ReplayMetricsSummary;
import com.shadowbase.service.ReplayerService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/replay")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:5174", "http://localhost:3000", "http://127.0.0.1:5173"})
public class ReplayController {

    private final ReplayerService replayerService;

    public ReplayController(ReplayerService replayerService) {
        this.replayerService = replayerService;
    }

    @GetMapping("/metrics")
    public ResponseEntity<ReplayMetricsSummary> getMetrics(@RequestParam(required = false) String environmentId) {
        return ResponseEntity.ok(replayerService.getMetrics(environmentId));
    }

    @GetMapping("/events")
    public ResponseEntity<List<ReplayEvent>> getEvents(
            @RequestParam(required = false) String environmentId,
            @RequestParam(defaultValue = "50") int limit) {
        return ResponseEntity.ok(replayerService.getRecentEvents(environmentId, limit));
    }

    @PostMapping("/simulate")
    public ResponseEntity<Map<String, Object>> simulateTraffic(@RequestBody Map<String, Object> request) {
        String environmentId = (String) request.get("environmentId");
        int count = request.containsKey("count") ? ((Number) request.get("count")).intValue() : 10;

        if (environmentId == null || environmentId.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "environmentId is required"));
        }

        List<ReplayEvent> events = replayerService.simulateTraffic(environmentId, count);
        ReplayMetricsSummary metrics = replayerService.getMetrics(environmentId);

        return ResponseEntity.ok(Map.of(
                "environmentId", environmentId,
                "replayedCount", events.size(),
                "metrics", metrics,
                "recentEvents", events
        ));
    }

    @PostMapping("/reset")
    public ResponseEntity<Map<String, String>> resetMetrics(@RequestParam(required = false) String environmentId) {
        replayerService.resetMetrics(environmentId);
        return ResponseEntity.ok(Map.of("message", "Metrics reset successfully"));
    }
}
