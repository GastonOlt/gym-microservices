package com.gym.workload;

import com.gym.workload.model.ActionType;
import com.gym.workload.model.WorkloadUpdate;
import com.gym.workload.service.TrainerWorkloadService;
import com.gym.workload.web.logging.TransactionIdFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TrainerWorkloadApiTest {

    private static final String WORKLOADS = "/api/v1/trainer-workloads";
    private static final String ISSUER = "gym-crm";
    private static final String AUDIENCE = "trainer-workload-service";
    private static final String READ = "workload:read";

    @Autowired
    private MockMvc mockMvc;

    @Value("${workload.security.jwt.secret}")
    private String secret;

    @Autowired
    private TrainerWorkloadService workloadService;

    private String trainer;

    @BeforeEach
    void setUp() {
        trainer = "Trainer-" + UUID.randomUUID();
        workloadService.updateWorkload(new WorkloadUpdate(trainer, "Maria", "Lopez", true,
                LocalDate.of(2026, 12, 15), 60, ActionType.ADD));
    }

    @Test
    void validTokenShouldReadTheWorkload() throws Exception {
        String token = token(READ, ISSUER, AUDIENCE, inFiveMinutes());

        mockMvc.perform(withToken(getWorkload(), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.years[0].months[0].trainingSummaryDuration").value(60));
        mockMvc.perform(withToken(get(WORKLOADS + "/" + trainer + "/years/2026/months/12"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trainingSummaryDuration").value(60));
    }

    @Test
    void workloadShouldNotBeUpdatedByRest() throws Exception {
        mockMvc.perform(withToken(post(WORKLOADS + "/" + trainer), token(READ, ISSUER, AUDIENCE, inFiveMinutes())))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void transactionIdOfTheCallerShouldBeReturned() throws Exception {
        mockMvc.perform(withToken(getWorkload(), token(READ, ISSUER, AUDIENCE, inFiveMinutes()))
                        .header(TransactionIdFilter.HEADER, "tx-42"))
                .andExpect(status().isOk())
                .andExpect(header().string(TransactionIdFilter.HEADER, "tx-42"));
    }

    @Test
    void requestWithoutTokenShouldBeUnauthorized() throws Exception {
        mockMvc.perform(getWorkload())
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE))
                .andExpect(jsonPath("$.message").value("Missing, invalid or expired token"));
    }

    @Test
    void tokenWithoutReadScopeShouldBeForbidden() throws Exception {
        mockMvc.perform(withToken(getWorkload(), token("other:scope", ISSUER, AUDIENCE, inFiveMinutes())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("The token does not have the required scope"));
    }

    @Test
    void tokenForAnotherAudienceShouldBeUnauthorized() throws Exception {
        mockMvc.perform(withToken(getWorkload(), token(READ, ISSUER, "another-service", inFiveMinutes())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenFromAnotherIssuerShouldBeUnauthorized() throws Exception {
        mockMvc.perform(withToken(getWorkload(), token(READ, "unknown-issuer", AUDIENCE, inFiveMinutes())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenShouldBeUnauthorized() throws Exception {
        mockMvc.perform(withToken(getWorkload(),
                        token(READ, ISSUER, AUDIENCE, Instant.now().minus(5, ChronoUnit.MINUTES))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void swaggerContractShouldBePublic() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/trainer-workloads/{username}'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/trainer-workloads']").doesNotExist());
    }

    private String token(String scope, String issuer, String audience, Instant expiresAt) {
        JwtEncoder encoder = NimbusJwtEncoder
                .withSecretKey(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
                .algorithm(MacAlgorithm.HS256)
                .build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("gym-crm")
                .audience(List.of(audience))
                .issuedAt(expiresAt.minus(10, ChronoUnit.MINUTES))
                .expiresAt(expiresAt)
                .claim("scope", scope)
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    private MockHttpServletRequestBuilder getWorkload() {
        return get(WORKLOADS + "/" + trainer);
    }

    private static Instant inFiveMinutes() {
        return Instant.now().plus(5, ChronoUnit.MINUTES);
    }

    private static MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }
}
