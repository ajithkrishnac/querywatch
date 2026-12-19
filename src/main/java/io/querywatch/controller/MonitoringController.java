package io.querywatch.controller;

import io.querywatch.service.MonitoringService;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MonitoringController {
    private final MonitoringService service;

    public MonitoringController(MonitoringService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    public Map<String, Object> overview() { return service.overview(); }

    @GetMapping("/slow-queries")
    public List<Map<String, Object>> slowQueries() { return service.slowQueries(); }

    @GetMapping("/sessions")
    public List<Map<String, Object>> sessions() { return service.sessions(); }

    @GetMapping("/health")
    public Map<String, Object> health() { return service.health(); }
}
