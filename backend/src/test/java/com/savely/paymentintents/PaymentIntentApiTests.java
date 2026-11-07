package com.savely.paymentintents;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import tools.jackson.databind.json.JsonMapper;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest 
@AutoConfigureMockMvc
@ActiveProfiles("test") 
public class PaymentIntentApiTests {
    @Autowired
    private MockMvc mockMvc;
    @Autowired 
    private JsonMapper jsonMapper;

    @Test 
    void create_validRequest_returnsCreatedIntent() throws Exception {
        mockMvc.perform(
            post("/api/payment-intents")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"amount":20.00,"currency":"SGD"}
                    """)
            
        )
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.currency").value("SGD"))
        .andExpect(jsonPath("$.status").value("CREATED"))
        .andExpect(jsonPath("$.id").isNotEmpty())
        .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    void create_zeroAmount_returnsBadRequest() throws Exception {
        mockMvc.perform(
            post("/api/payment-intents")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"amount":0, "currency":"SGD"}
                    """)
        )
        .andExpect(status().isBadRequest());
    }

    @Test
    void create_negativeAmount_returnsBadRequest() throws Exception {
        mockMvc.perform(
            post("/api/payment-intents")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"amount":-5.00, "currency":"SGD"}
                    """)
        )
        .andExpect(status().isBadRequest());
    }

    @Test
    void create_excessDecimalPlaces_returnsBadRequest() throws Exception {
        mockMvc.perform(
            post("/api/payment-intents")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"amount":20.123, "currency":"SGD"}
                    """)
        )
        .andExpect(status().isBadRequest());
    }

    @Test
    void create_missingAmount_returnsBadRequest() throws Exception {
        mockMvc.perform(
            post("/api/payment-intents")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"currency":"SGD"}
                    """)
        )
        .andExpect(status().isBadRequest());
    }

    @Test
    void create_unsupportedCurrency_returnsBadRequest() throws Exception {
        mockMvc.perform(
            post("/api/payment-intents")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"amount":20.00, "currency":"USD"}
                    """)
        )
        .andExpect(status().isBadRequest());
    }

    @Test
    void findById_unknownId_returnsNotFound() throws Exception {
        mockMvc.perform(
            get("/api/payment-intents/{id}", UUID.randomUUID())
        )
        .andExpect(status().isNotFound());
    }

    @Test
    void findById_invalidId_returnsBadRequest() throws Exception {
        mockMvc.perform(
            get("/api/payment-intents/{id}", "not-a-uuid")
        )
        .andExpect(status().isBadRequest());
    }

    @Test
    void create_thenRetrieve_returnsSameIntent() throws Exception {
        MvcResult createResult = mockMvc.perform(
                                    post("/api/payment-intents") 
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("""
                                            {"amount":20.00, "currency":"SGD"}
                                            """)
                                    )
                                    .andExpect(status().isCreated())
                                    .andReturn();

        PaymentIntent created = jsonMapper.readValue(
            createResult.getResponse().getContentAsString(),
            PaymentIntent.class
        );
        
        MvcResult getResult = mockMvc.perform(
                                get("/api/payment-intents/{id}", created.id())
                                )
                                .andExpect(status().isOk())
                                .andReturn();
        
        PaymentIntent retrieved = jsonMapper.readValue(
            getResult.getResponse().getContentAsString(),
            PaymentIntent.class
        );

        assertEquals(created, retrieved);
    }

    @Test
    void create_sameKeyButDifferentAmount_returnsConflict() throws Exception {
        String key = UUID.randomUUID().toString();

        mockMvc.perform(
            post("/api/payment-intents")
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"amount":20.00, "currency":"SGD"}
                    """)
        )
        .andExpect(status().isCreated());

        mockMvc.perform(
            post("/api/payment-intents")
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"amount":30.00, "currency":"SGD"}
                    """)
        )
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.status").value(409))
        .andExpect(jsonPath("$.code").value("IDEMPOTENCY_CONFLICT"))
        .andExpect(jsonPath("$.message").isNotEmpty())
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.path").value("/api/payment-intents"));
    }

    @Test
    void create_invalidIdempotencyKeys_returnsBadRequest() throws Exception {
        String[] invalidKeys = {"", "   ", "x".repeat(129)};
        
        for (String key : invalidKeys) {
            mockMvc.perform(
                post("/api/payment-intents")
                    .header("Idempotency-Key", key)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {"amount":20.00, "currency":"SGD"}
                        """)
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.code").value("INVALID_IDEMPOTENCY_KEY"))
            .andExpect(jsonPath("$.message").isNotEmpty());
        }
    
    }   

    @Test 
    void create_maxLengthIdempotencyKey_returnsCreated() throws Exception {
        String key = UUID.randomUUID().toString() + "x".repeat(92);

        assertEquals(128, key.length());

        mockMvc.perform(
            post("/api/payment-intents")
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"amount":"20.00", "currency":"SGD"}
                    """)
        )
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").isNotEmpty());
    }
}
