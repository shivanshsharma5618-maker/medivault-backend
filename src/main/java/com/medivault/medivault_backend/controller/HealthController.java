package com.medivault.medivault_backend.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    @GetMapping("/api/health")
    public String health() {
        return "✅ MediVault backend is running!";
    }

    @GetMapping("/")
    public String home() {
        return "Welcome to MediVault backend!";
    }
}


