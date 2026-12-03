package com.savely.users;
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
public class UserApiTests {
    @Autowired 
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private JsonMapper jsonMapper;

    @Test
    void create_validRequest_returnsPersistedUser() throws Exception {
        MvcResult createRequest = mockMvc.perform(
            post("/api/users")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"displayName": "John"}
                """)
        )
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.displayName").value("John"))
        .andExpect(jsonPath("$.createdAt").isNotEmpty())
        .andExpect(jsonPath("$.id").isNotEmpty())
        .andReturn();

        UserResponse response = jsonMapper.readValue(
            createRequest.getResponse().getContentAsString(),
            UserResponse.class
        );

        UserEntity stored = userRepository.findById(response.id())
            .orElseThrow();
        
        assertEquals(response.id(), stored.getId());
        assertEquals(response.displayName(), stored.getDisplayName());
        assertEquals(response.createdAt(), stored.getCreatedAt());
    }

    @Test
    void create_blankDisplayName_returnsBadRequest() throws Exception {
        mockMvc.perform(
            post("/api/users")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"displayName": "   "}
                """)
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
        .andExpect(jsonPath("$.message").isNotEmpty());


    }

    @Test
    void create_maxLengthDisplayName_returnsCreated() throws Exception{
        String displayName = "A".repeat(100);
        MvcResult createRequest = mockMvc.perform(
            post("/api/users")
            .contentType(MediaType.APPLICATION_JSON)
            .content(jsonMapper.writeValueAsString(
                new CreateUserRequest(displayName)
            ))
            )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.displayName").value(displayName))
            .andReturn();
        
        UserResponse response = jsonMapper.readValue(
            createRequest.getResponse().getContentAsString(),
            UserResponse.class
        );

        UserEntity stored = userRepository.findById(response.id())
            .orElseThrow();
        
        assertEquals(response.id(), stored.getId());
        assertEquals(displayName, stored.getDisplayName());
    }

    @Test 
    void create_oversizedDisplayName_returnsBadRequest() throws Exception {
        String displayName = "A".repeat(101);
        mockMvc.perform(
            post("/api/users")
            .contentType(MediaType.APPLICATION_JSON)
            .content(jsonMapper.writeValueAsString(
                new CreateUserRequest(displayName)
            ))
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
            .andExpect(jsonPath("$.message").isNotEmpty());
    }
}