package com.medivault.medivault_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MedivaultBackendApplication {
	public static void main(String[] args) {
		SpringApplication.run(MedivaultBackendApplication.class, args);
	}
}