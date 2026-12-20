package com.gym.workload.web.controller;

import com.gym.workload.exception.TrainerWorkloadNotFoundException;
import com.gym.workload.model.ActionType;
import com.gym.workload.model.TrainerStatus;
import com.gym.workload.model.TrainerWorkload;
import com.gym.workload.model.WorkloadUpdate;
import com.gym.workload.service.TrainerWorkloadService;
import com.gym.workload.web.exception.GlobalExceptionHandler;
import com.gym.workload.web.mapper.TrainerWorkloadMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TrainerWorkloadControllerTest {

    private static final String TRAINER = "Maria.Lopez";
    private static final String WORKLOADS = "/api/v1/trainer-workloads";
    private static final String BODY = """
            {"username":"Maria.Lopez","firstName":"Maria","lastName":"Lopez","isActive":true,
             "trainingDate":"2026-12-15","trainingDuration":60,"actionType":"ADD"}""";

    @Mock
    private TrainerWorkloadService workloadService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TrainerWorkloadController(workloadService, new TrainerWorkloadMapper()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void updateWorkloadShouldReturnOkAndPassTheTrainingToTheService() throws Exception {
        mockMvc.perform(post(WORKLOADS).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());

        verify(workloadService).updateWorkload(new WorkloadUpdate(TRAINER, "Maria", "Lopez", true,
                LocalDate.of(2026, 12, 15), 60, ActionType.ADD));
    }

    @Test
    void updateWorkloadShouldAcceptDeleteAction() throws Exception {
        String body = BODY.replace("\"ADD\"", "\"DELETE\"").replace("\"isActive\":true", "\"isActive\":false");

        mockMvc.perform(post(WORKLOADS).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());

        verify(workloadService).updateWorkload(new WorkloadUpdate(TRAINER, "Maria", "Lopez", false,
                LocalDate.of(2026, 12, 15), 60, ActionType.DELETE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"username\":\"Maria.Lopez\"", "\"isActive\":true", "\"trainingDate\":\"2026-12-15\"",
            "\"actionType\":\"ADD\""})
    void updateWorkloadShouldRejectMissingFields(String field) throws Exception {
        String body = BODY.replace(field + ",", "").replace("," + field, "");

        mockMvc.perform(post(WORKLOADS).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"));
        verifyNoInteractions(workloadService);
    }

    @Test
    void updateWorkloadShouldRejectNonPositiveDuration() throws Exception {
        String body = BODY.replace("\"trainingDuration\":60", "\"trainingDuration\":0");

        mockMvc.perform(post(WORKLOADS).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", hasItem("trainingDuration: must be greater than 0")));
        verifyNoInteractions(workloadService);
    }

    @Test
    void updateWorkloadShouldRejectUnknownAction() throws Exception {
        String body = BODY.replace("\"ADD\"", "\"UPDATE\"");

        mockMvc.perform(post(WORKLOADS).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed or missing request body"));
        verifyNoInteractions(workloadService);
    }

    @Test
    void updateWorkloadShouldRejectNonJsonContent() throws Exception {
        mockMvc.perform(post(WORKLOADS).contentType(MediaType.TEXT_PLAIN).content(BODY))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void getWorkloadShouldReturnTheYearsAndMonths() throws Exception {
        TrainerWorkload workload = TrainerWorkload.empty(TRAINER)
                .withProfile("Maria", "Lopez", TrainerStatus.ACTIVE)
                .withMonthDuration(YearMonth.of(2026, 12), 120);
        when(workloadService.getWorkload(TRAINER)).thenReturn(workload);

        mockMvc.perform(get(WORKLOADS + "/" + TRAINER))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"username":"Maria.Lopez","firstName":"Maria","lastName":"Lopez","status":"ACTIVE",
                         "years":[{"year":2026,"months":[{"month":12,"trainingSummaryDuration":120}]}]}"""));
    }

    @Test
    void getWorkloadShouldReturnNotFoundForUnknownTrainer() throws Exception {
        when(workloadService.getWorkload(TRAINER)).thenThrow(new TrainerWorkloadNotFoundException(TRAINER));

        mockMvc.perform(get(WORKLOADS + "/" + TRAINER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Workload of trainer 'Maria.Lopez' not found"));
    }

    @Test
    void getMonthlyWorkloadShouldReturnTheDurationOfTheMonth() throws Exception {
        when(workloadService.getMonthlyDuration(TRAINER, YearMonth.of(2026, 12))).thenReturn(120);

        mockMvc.perform(get(WORKLOADS + "/" + TRAINER + "/years/2026/months/12"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"username":"Maria.Lopez","year":2026,"month":12,"trainingSummaryDuration":120}"""));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/years/2026/months/13", "/years/2026/months/0", "/years/1800/months/1"})
    void getMonthlyWorkloadShouldRejectInvalidPeriods(String path) throws Exception {
        mockMvc.perform(get(WORKLOADS + "/" + TRAINER + path))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"));
        verifyNoInteractions(workloadService);
    }

    @Test
    void getMonthlyWorkloadShouldRejectNonNumericMonth() throws Exception {
        mockMvc.perform(get(WORKLOADS + "/" + TRAINER + "/years/2026/months/december"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for 'month'"));
    }

    @Test
    void unsupportedMethodShouldReturnMethodNotAllowed() throws Exception {
        mockMvc.perform(delete(WORKLOADS + "/" + TRAINER))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void unexpectedErrorShouldReturnAGenericMessage() throws Exception {
        when(workloadService.getWorkload(TRAINER)).thenThrow(new NullPointerException("internal detail"));

        mockMvc.perform(get(WORKLOADS + "/" + TRAINER))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Unexpected error, please contact support"))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    void responseShouldListEveryYear() throws Exception {
        TrainerWorkload workload = TrainerWorkload.empty(TRAINER)
                .withMonthDuration(YearMonth.of(2026, 12), 60)
                .withMonthDuration(YearMonth.of(2027, 1), 30);
        when(workloadService.getWorkload(TRAINER)).thenReturn(workload);

        mockMvc.perform(get(WORKLOADS + "/" + TRAINER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.years[*].year", contains(2026, 2027)));
    }
}
