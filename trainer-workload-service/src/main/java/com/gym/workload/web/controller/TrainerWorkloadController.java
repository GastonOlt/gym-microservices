package com.gym.workload.web.controller;

import com.gym.workload.service.TrainerWorkloadService;
import com.gym.workload.web.config.ApiPaths;
import com.gym.workload.web.config.OpenApiConfig;
import com.gym.workload.web.dto.request.TrainerWorkloadRequest;
import com.gym.workload.web.dto.response.ErrorResponse;
import com.gym.workload.web.dto.response.MonthlyWorkloadResponse;
import com.gym.workload.web.dto.response.TrainerWorkloadResponse;
import com.gym.workload.web.mapper.TrainerWorkloadMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;

@RestController
@RequestMapping(ApiPaths.TRAINER_WORKLOADS)
@Tag(name = "Trainer workloads", description = "Monthly summary of the training hours of each trainer")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
@ApiResponse(responseCode = "401", description = "Missing, invalid or expired token",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
@ApiResponse(responseCode = "403", description = "The token does not have the required scope",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
public class TrainerWorkloadController {

    private final TrainerWorkloadService workloadService;
    private final TrainerWorkloadMapper workloadMapper;

    public TrainerWorkloadController(TrainerWorkloadService workloadService, TrainerWorkloadMapper workloadMapper) {
        this.workloadService = workloadService;
        this.workloadMapper = workloadMapper;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Update the workload of a trainer",
            description = "ADD sums the training duration to the month of the training; DELETE subtracts it. "
                    + "Requires the scope workload:write")
    @ApiResponse(responseCode = "200", description = "Workload updated")
    @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public void updateWorkload(@Valid @RequestBody TrainerWorkloadRequest request) {
        workloadService.updateWorkload(workloadMapper.toUpdate(request));
    }

    @GetMapping("/{username}")
    @Operation(summary = "Get the workload of a trainer", description = "Requires the scope workload:read")
    @ApiResponse(responseCode = "200", description = "Workload of the trainer, grouped by year and month")
    @ApiResponse(responseCode = "404", description = "The trainer has no workload",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public TrainerWorkloadResponse getWorkload(@PathVariable String username) {
        return workloadMapper.toResponse(workloadService.getWorkload(username));
    }

    @GetMapping("/{username}/years/{year}/months/{month}")
    @Operation(summary = "Get the training duration of a trainer in a month",
            description = "Requires the scope workload:read")
    @ApiResponse(responseCode = "200", description = "Total duration of the month, 0 when there are no trainings")
    @ApiResponse(responseCode = "400", description = "Invalid year or month",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "The trainer has no workload",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public MonthlyWorkloadResponse getMonthlyWorkload(@PathVariable String username,
                                                      @PathVariable @Min(1900) @Max(9999) int year,
                                                      @PathVariable @Min(1) @Max(12) int month) {
        YearMonth period = YearMonth.of(year, month);
        return workloadMapper.toMonthlyResponse(username, period,
                workloadService.getMonthlyDuration(username, period));
    }
}
