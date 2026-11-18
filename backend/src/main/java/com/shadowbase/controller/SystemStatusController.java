package com.shadowbase.controller;

import com.shadowbase.service.EnvironmentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/status")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:5174", "http://localhost:3000", "http://127.0.0.1:5173"})
public class SystemStatusController {

    private final EnvironmentService environmentService;

    public SystemStatusController(EnvironmentService environmentService) {
        this.environmentService = environmentService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getSystemStatus() {
        int activeEnvironments = environmentService.listEnvironments().size();

        return ResponseEntity.ok(Map.of(
                "application", "ShadowBase Backend",
                "version", "0.0.1-SNAPSHOT",
                "status", "UP",
                "activeShadowEnvironments", activeEnvironments,
                "testcontainersSupported", true,
                "cdcProvider", "Debezium / Kafka CDC",
                "streamReplayer", "Java Stream Replayer API",
                "timestamp", System.currentTimeMillis()
        ));
    }
}
