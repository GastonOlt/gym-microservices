package com.gym.workload.web.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(title = "Trainer Workload API", version = "v1",
        description = "Monthly summary of the training hours of each trainer, fed by the Gym CRM"))
@SecurityScheme(name = OpenApiConfig.BEARER_AUTH, type = SecuritySchemeType.HTTP, scheme = "bearer",
        bearerFormat = "JWT", description = "Service JWT issued by gym-crm with the scope workload:write or "
        + "workload:read")
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";
}
