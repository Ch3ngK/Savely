package com.savely.health;
import org.springframework.web.bind.annotation.RestController ;
import org.springframework.web.bind.annotation.GetMapping;

@RestController
public class HealthController {
    @GetMapping("/api/health")
    public HealthResponse health() {
        return new HealthResponse("UP", "savely-api");
    }

}
