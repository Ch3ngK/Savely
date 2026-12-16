package com.savely.auth;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.MediaType;
import java.util.UUID;


import tools.jackson.databind.json.JsonMapper;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class AuthApiTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Test
    void valid_request_with_valid_email() throws Exception {
        String displayName = "Adam";
        String email = "Adam" + UUID.randomUUID() + "@example.com";
        String rawPassword = "Adam-test-password";
        RegisterRequest request = new RegisterRequest(displayName, email, rawPassword);
        mockMvc.perform(
            post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(jsonMapper.writeValueAsString(request))
        )

        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").isNotEmpty())
        .andExpect(jsonPath("$.displayName").value(displayName))
        .andExpect(jsonPath("$.createdAt").isNotEmpty())
        .andExpect(jsonPath("$.password").doesNotExist())
        .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void register_twice_with_same_email_diff_capitalization() throws Exception {
        String displayName = "Adam";
        UUID id = UUID.randomUUID();
        String email = "Adam" + id + "@example.com";
        String email2 = "adam" + id + "@example.com";
        String rawPassword = "Adam-test-password";

        RegisterRequest request1 = new RegisterRequest(displayName, email, rawPassword);
        RegisterRequest request2 = new RegisterRequest(displayName, email2, rawPassword);

        mockMvc.perform(
            post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(jsonMapper.writeValueAsString(request1))
        )
        .andExpect(status().isCreated());

        mockMvc.perform(
            post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(jsonMapper.writeValueAsString(request2))
        )
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.status").value(409))
        .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_REGISTERED"))
        .andExpect(jsonPath("$.message").isNotEmpty());

    }
    @Test
    void register_invalidEmail_returnsBadRequest() throws Exception {
        RegisterRequest request = new RegisterRequest(
            "Adam", "invalid-email-" + UUID.randomUUID(), "Adam-test-password"
        );

        mockMvc.perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request))
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void register_fourteenCharacterPassword_returnsBadRequest() throws Exception {
        registerWithPassword("a".repeat(14))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void register_fifteenCharacterPassword_returnsCreated() throws Exception {
        registerWithPassword("a".repeat(15))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andExpect(jsonPath("$.password").doesNotExist())
            .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void register_seventyTwoBytePassword_returnsCreated() throws Exception {
        registerWithPassword("a".repeat(72))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andExpect(jsonPath("$.password").doesNotExist())
            .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void register_seventyThreeBytePassword_returnsBadRequest() throws Exception {
        registerWithPassword("a".repeat(73))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void register_multibytePasswordOverByteLimit_returnsBadRequest() throws Exception {
        // Each character uses three UTF-8 bytes: 25 characters use 75 bytes.
        registerWithPassword("\u754c".repeat(25))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    private ResultActions registerWithPassword(String password) throws Exception {
        RegisterRequest request = new RegisterRequest(
            "Adam", "adam-" + UUID.randomUUID() + "@example.com", password
        );

        return mockMvc.perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request))
        );
    }
}
