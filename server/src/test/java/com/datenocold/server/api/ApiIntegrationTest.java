package com.datenocold.server.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:datenocold-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.h2.console.enabled=false",
        "datenocold.admin.token=test-admin-token",
        "datenocold.ai.api-key="
})
class ApiIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldReturnHealthStatus() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("UP")))
                .andExpect(jsonPath("$.service", is("datenocold-server")));
    }

    @Test
    void shouldReturnOfficialModelsAndInitialCredits() throws Exception {
        mockMvc.perform(get("/api/v1/ai/models").param("userId", "u-models"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creditBalance", is(20)))
                .andExpect(jsonPath("$.models[*].id", hasItem("deepseek-chat")));
    }

    @Test
    void shouldGrantCreditsForUser() throws Exception {
        mockMvc.perform(post("/api/v1/admin/credits/grant")
                        .header("X-Admin-Token", "test-admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "u-credit",
                                  "amount": 8,
                                  "reason": "manual test grant"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId", is("u-credit")))
                .andExpect(jsonPath("$.balance", is(28)));
    }

    @Test
    void shouldManageOfficialModelConfig() throws Exception {
        mockMvc.perform(post("/api/v1/admin/models")
                        .header("X-Admin-Token", "test-admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": "admin-test-model",
                                  "displayName": "Admin Test",
                                  "baseUrl": "https://api.example.com/v1",
                                  "modelName": "admin-chat",
                                  "thinkingModelName": "admin-reasoner",
                                  "apiKey": "sk-test-secret",
                                  "supportsThinking": true,
                                  "creditCost": 5,
                                  "enabled": true,
                                  "description": "Configured from admin console.",
                                  "sortOrder": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is("admin-test-model")))
                .andExpect(jsonPath("$.apiKeyConfigured", is(true)))
                .andExpect(jsonPath("$.apiKeyPreview", is("sk-t...cret")));

        mockMvc.perform(get("/api/v1/ai/models").param("userId", "u-admin-models"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.models[0].id", is("admin-test-model")))
                .andExpect(jsonPath("$.models[0].creditCost", is(5)));
    }

    @Test
    void shouldCreateUpdateAndListPersonProfile() throws Exception {
        mockMvc.perform(put("/api/v1/users/u-test/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nickname": "Tester",
                                  "datingStyle": "Calm",
                                  "city": "Hangzhou",
                                  "preferredTone": "Natural"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId", is("u-test")))
                .andExpect(jsonPath("$.nickname", is("Tester")));

        mockMvc.perform(post("/api/v1/users/u-test/people")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "alias": "A",
                                  "relationshipStage": "first date",
                                  "personalityTags": "quiet",
                                  "likes": "coffee",
                                  "dislikes": "",
                                  "talkedTopics": "",
                                  "nextTopics": "movies",
                                  "notes": "prefers quiet places"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId", is("u-test")))
                .andExpect(jsonPath("$.alias", is("A")));

        mockMvc.perform(get("/api/v1/users/u-test/people").param("keyword", "coffee"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].alias", is("A")));
    }

    @Test
    void shouldReturnValidationErrorForInvalidFavoriteRequest() throws Exception {
        mockMvc.perform(post("/api/v1/users/u-test/favorites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetType": "",
                                  "title": "Saved",
                                  "content": "Text"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("VALIDATION_FAILED")));
    }

    @Test
    void shouldBlockUnsafeAiInputBeforeProviderCall() throws Exception {
        mockMvc.perform(post("/api/v1/ai/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "u-test",
                                  "type": "physical_boundary",
                                  "title": "boundary check",
                                  "details": {
                                    "goal": "\\u4eb2\\u5979"
                                  },
                                  "model": "deepseek-chat",
                                  "thinkingEnabled": true
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("UNSAFE_INPUT")));
    }

    @Test
    void shouldReturnAiKeyMissingWhenValidationNeedsProvider() throws Exception {
        mockMvc.perform(post("/api/v1/ai/validate-model")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "u-test",
                                  "model": "deepseek-chat",
                                  "thinkingEnabled": true
                                }
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code", is("AI_KEY_MISSING")));
    }

    @Test
    void shouldReturnEmptyGenerationsForNewUser() throws Exception {
        mockMvc.perform(get("/api/v1/users/new-user/generations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", empty()));
    }
}
