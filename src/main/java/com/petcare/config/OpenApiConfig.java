package com.petcare.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "PetCare API",
                version = "1.0.0",
                description = "REST API documentation for the PetCare application"
        )
)
public class OpenApiConfig {
}