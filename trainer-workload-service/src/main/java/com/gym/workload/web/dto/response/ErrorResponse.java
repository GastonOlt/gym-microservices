package com.gym.workload.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(description = "Error returned by every endpoint when the request fails")
public record ErrorResponse(
        Instant timestamp,
        @Schema(example = "404") int status,
        @Schema(example = "Not Found") String error,
        @Schema(example = "Workload of trainer 'Maria.Lopez' not found") String message,
        @Schema(example = "/api/v1/trainer-workloads/Maria.Lopez") String path,
        @Schema(description = "Id to find every log line of the failed request") String transactionId,
        @Schema(description = "Field errors, only for validation failures") List<String> details) {
}
