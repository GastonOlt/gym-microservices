package com.gym.workload;

import com.gym.workload.web.logging.TransactionIdFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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
    private static final String READ_WRITE = "workload:write workload:read";

    @Autowired
    private MockMvc mockMvc;

    @Value("${workload.security.jwt.secret}")
    private String secret;

    @Test
    void validTokenShouldUpdateAndReadTheWorkload() throws Exception {
        String trainer = uniqueTrainer();
        String token = token(READ_WRITE, ISSUER, AUDIENCE, Instant.now().plus(5, ChronoUnit.MINUTES));

        mockMvc.perform(withToken(addTraining(trainer), token)).andExpect(status().isOk());
        mockMvc.perform(withToken(addTraining(trainer), token)).andExpect(status().isOk());

        mockMvc.perform(withToken(get(WORKLOADS + "/" + trainer + "/years/2026/months/12"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trainingSummaryDuration").value(120));
        mockMvc.perform(withToken(get(WORKLOADS + "/" + trainer), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.years[0].months[0].trainingSummaryDuration").value(120));
    }

    @Test
    void transactionIdOfTheUpstreamServiceShouldBeReturned() throws Exception {
        String token = token(READ_WRITE, ISSUER, AUDIENCE, Instant.now().plus(5, ChronoUnit.MINUTES));

        mockMvc.perform(withToken(addTraining(uniqueTrainer()), token).header(TransactionIdFilter.HEADER, "tx-42"))
                .andExpect(status().isOk())
                .andExpect(header().string(TransactionIdFilter.HEADER, "tx-42"));
    }

    @Test
    void requestWithoutTokenShouldBeUnauthorized() throws Exception {
        mockMvc.perform(addTraining(uniqueTrainer()))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE))
                .andExpect(jsonPath("$.message").value("Missing, invalid or expired token"));
    }

    @Test
    void tokenWithoutWriteScopeShouldBeForbiddenToUpdate() throws Exception {
        String token = token("workload:read", ISSUER, AUDIENCE, Instant.now().plus(5, ChronoUnit.MINUTES));

        mockMvc.perform(withToken(addTraining(uniqueTrainer()), token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("The token does not have the required scope"));
    }

    @Test
    void tokenWithoutReadScopeShouldBeForbiddenToRead() throws Exception {
        String token = token("workload:write", ISSUER, AUDIENCE, Instant.now().plus(5, ChronoUnit.MINUTES));

        mockMvc.perform(withToken(get(WORKLOADS + "/" + uniqueTrainer()), token)).andExpect(status().isForbidden());
    }

    @Test
    void tokenForAnotherAudienceShouldBeUnauthorized() throws Exception {
        String token = token(READ_WRITE, ISSUER, "another-service", Instant.now().plus(5, ChronoUnit.MINUTES));

        mockMvc.perform(withToken(addTraining(uniqueTrainer()), token)).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenFromAnotherIssuerShouldBeUnauthorized() throws Exception {
        String token = token(READ_WRITE, "unknown-issuer", AUDIENCE, Instant.now().plus(5, ChronoUnit.MINUTES));

        mockMvc.perform(withToken(addTraining(uniqueTrainer()), token)).andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenShouldBeUnauthorized() throws Exception {
        String token = token(READ_WRITE, ISSUER, AUDIENCE, Instant.now().minus(5, ChronoUnit.MINUTES));

        mockMvc.perform(withToken(addTraining(uniqueTrainer()), token)).andExpect(status().isUnauthorized());
    }

    @Test
    void swaggerContractShouldBePublic() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/trainer-workloads']").exists());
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

    private static MockHttpServletRequestBuilder addTraining(String trainer) {
        return post(WORKLOADS).contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"%s","firstName":"Maria","lastName":"Lopez","isActive":true,
                 "trainingDate":"2026-12-15","trainingDuration":60,"actionType":"ADD"}""".formatted(trainer));
    }

    private static MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    private static String uniqueTrainer() {
        return "Trainer-" + UUID.randomUUID();
    }
}
