package com.datenocold.server.ai;

import com.datenocold.server.api.Dtos;
import com.datenocold.server.audit.AuditService;
import com.datenocold.server.config.ServerProperties;
import com.datenocold.server.credit.CreditService;
import com.datenocold.server.data.UserDataService;
import com.datenocold.server.error.ApiException;
import com.datenocold.server.safety.SafetyPolicy;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiProxyService {
    private final ServerProperties properties;
    private final OfficialModelService officialModelService;
    private final SafetyPolicy safetyPolicy;
    private final AuditService auditService;
    private final CreditService creditService;
    private final UserDataService userDataService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public AiProxyService(
            ServerProperties properties,
            OfficialModelService officialModelService,
            SafetyPolicy safetyPolicy,
            AuditService auditService,
            CreditService creditService,
            UserDataService userDataService,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.officialModelService = officialModelService;
        this.safetyPolicy = safetyPolicy;
        this.auditService = auditService;
        this.creditService = creditService;
        this.userDataService = userDataService;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(properties.getAi().getConnectTimeoutMs()))
                .build();
    }

    public Dtos.AiAdviceResponse generate(Dtos.GenerateAdviceRequest request) {
        userDataService.getOrCreateUser(request.userId());
        safetyPolicy.blockedInputReason(request.details()).ifPresent(reason -> {
            auditService.record(request.userId(), "BLOCKED_INPUT", "HIGH", reason, request.details().toString());
            throw new ApiException(HttpStatus.BAD_REQUEST, "UNSAFE_INPUT", "This request crosses safety or consent boundaries.");
        });

        boolean thinking = Boolean.TRUE.equals(request.thinkingEnabled());
        OfficialModelService.OfficialModel officialModel = officialModelService.requireEnabledModel(resolveModel(request.model()));
        if (thinking && !officialModel.supportsThinking()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "THINKING_NOT_SUPPORTED", "This official model does not support thinking mode.");
        }
        creditService.ensureEnough(request.userId(), officialModel.creditCost());
        String model = modelNameFor(officialModel, thinking);
        String inputSummary = inputSummary(request.details());
        String rawContent = postChatCompletion(
                officialModel,
                model,
                thinking,
                List.of(
                        Map.of("role", "system", "content", systemPrompt()),
                        Map.of("role", "user", "content", userPrompt(request.type(), request.title(), request.details(), thinking))
                ),
                thinking ? 1400 : 1000
        );

        AdvicePayload payload = safetyPolicy.unsafeOutputReason(rawContent)
                .map(reason -> {
                    auditService.record(request.userId(), "UNSAFE_OUTPUT", "HIGH", reason, rawContent);
                    return new AdvicePayload(
                            request.title() + " safety rewrite",
                            inputSummary,
                            List.of(
                                    new Dtos.SectionDto("Blocked", "The model output contained unsafe pressure, manipulation, privacy, or consent risk.", "Warn"),
                                    new Dtos.SectionDto("Safe alternative", "Use respectful, low-pressure wording. If the other person hesitates, refuses, seems tired, or is affected by alcohol, stop escalation and leave room to exit.", "Good")
                            )
                    );
                })
                .orElseGet(() -> parseAdvice(request.title(), inputSummary, rawContent));

        int creditsRemaining = creditService.consume(request.userId(), officialModel.creditCost());
        String outputContent = toJson(payload);
        Dtos.GenerationDto generation = userDataService.addGeneration(
                request.userId(),
                request.type(),
                payload.title(),
                payload.inputSummary(),
                outputContent
        );
        return new Dtos.AiAdviceResponse(
                generation.id(),
                request.type(),
                payload.title(),
                payload.inputSummary(),
                payload.sections(),
                "OFFICIAL_MODEL",
                creditsRemaining,
                creditsRemaining
        );
    }

    public Dtos.ValidateModelResponse validateModel(Dtos.ValidateModelRequest request) {
        userDataService.getOrCreateUser(request.userId());
        boolean thinking = Boolean.TRUE.equals(request.thinkingEnabled());
        OfficialModelService.OfficialModel officialModel = officialModelService.requireAnyModel(request.model());
        if (thinking && !officialModel.supportsThinking()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "THINKING_NOT_SUPPORTED", "This official model does not support thinking mode.");
        }
        String model = modelNameFor(officialModel, thinking);
        String content = postChatCompletion(
                officialModel,
                model,
                thinking,
                List.of(
                        Map.of("role", "system", "content", "You validate OpenAI-compatible chat completion connectivity. Reply with OK only."),
                        Map.of("role", "user", "content", thinking
                                ? "Run a minimal reasoning-mode compatibility check and reply with OK only."
                                : "Reply with OK only.")
                ),
                128
        );
        if (content == null || content.isBlank()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "MODEL_EMPTY_RESPONSE", "The model returned an empty response.");
        }
        return new Dtos.ValidateModelResponse(true, model, thinking, "OK");
    }

    private String postChatCompletion(
            OfficialModelService.OfficialModel officialModel,
            String model,
            boolean thinking,
            List<Map<String, String>> messages,
            int maxTokens
    ) {
        if (officialModel.apiKey() == null || officialModel.apiKey().isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_KEY_MISSING", "Official model API key is not configured.");
        }
        try {
            String base = trimTrailingSlash(officialModel.baseUrl());
            String endpoint = base.endsWith("/chat/completions") ? base : base + "/chat/completions";
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", model);
            body.put("messages", messages);
            body.put("stream", false);
            body.put("max_tokens", maxTokens);
            if (!thinking) {
                body.put("temperature", 0.7);
            } else if (!model.toLowerCase().contains("deepseek")) {
                body.put("reasoning_effort", "medium");
                body.put("enable_thinking", true);
            }

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofMillis(properties.getAi().getReadTimeoutMs()))
                    .header("Content-Type", "application/json; charset=utf-8")
                    .header("Accept", "application/json")
                    .header("Authorization", "Bearer " + officialModel.apiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();
            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_HTTP_ERROR", "AI endpoint returned HTTP " + response.statusCode() + ".");
            }
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode choice = root.path("choices").isArray() && !root.path("choices").isEmpty() ? root.path("choices").get(0) : null;
            if (choice == null) {
                return response.body();
            }
            if (thinking && !hasThinkingEvidence(model, root, choice.path("message"))) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "THINKING_NOT_SUPPORTED", "The model response did not expose thinking-mode evidence.");
            }
            String content = choice.path("message").path("content").asText("");
            if (content.isBlank()) {
                content = choice.path("text").asText("");
            }
            return content.isBlank() ? response.body() : content;
        } catch (ApiException error) {
            throw error;
        } catch (Exception error) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_PROXY_FAILED", "AI proxy request failed.");
        }
    }

    private boolean hasThinkingEvidence(String model, JsonNode root, JsonNode message) {
        String lower = model == null ? "" : model.toLowerCase();
        if (lower.contains("reasoner")) {
            return true;
        }
        if (message.has("reasoning_content") || message.has("reasoning")) {
            return true;
        }
        return root.path("usage")
                .path("completion_tokens_details")
                .path("reasoning_tokens")
                .asInt(0) > 0;
    }

    private AdvicePayload parseAdvice(String fallbackTitle, String inputSummary, String rawContent) {
        try {
            String json = extractJsonObject(rawContent);
            JsonNode root = objectMapper.readTree(json);
            String title = root.path("title").asText(fallbackTitle);
            String summary = root.path("inputSummary").asText(inputSummary);
            List<Dtos.SectionDto> sections = new ArrayList<>();
            JsonNode sectionNodes = root.path("sections");
            if (sectionNodes.isArray()) {
                for (JsonNode section : sectionNodes) {
                    sections.add(new Dtos.SectionDto(
                            section.path("title").asText("Advice"),
                            section.path("content").asText(""),
                            section.path("tone").asText("Normal")
                    ));
                }
            }
            if (sections.isEmpty()) {
                sections.add(new Dtos.SectionDto("AI advice", rawContent, "Normal"));
            }
            return new AdvicePayload(title, summary, sections);
        } catch (Exception error) {
            String content = rawContent == null || rawContent.isBlank() ? "The model did not return usable content." : rawContent;
            return new AdvicePayload(fallbackTitle, inputSummary, List.of(new Dtos.SectionDto("AI advice", content, "Normal")));
        }
    }

    private String systemPrompt() {
        return """
                You are the AI dating scenario assistant for DateNoCold.
                Always respond in Simplified Chinese, but return strict JSON only.
                Rules:
                1. Only provide respectful, low-pressure, public-safety-aware advice.
                2. Never output PUA, manipulation, coercion, pressure, deception, privacy invasion, cold violence, or forced escalation.
                3. Advice must be concrete and directly executable.
                4. Wording should sound natural, calm, and non-greasy.
                5. Do not use Markdown or code fences.
                JSON shape:
                {
                  "title": "short title",
                  "inputSummary": "one sentence summary of user input",
                  "sections": [
                    {"title": "section title", "content": "concrete steps or wording", "tone": "Primary"},
                    {"title": "section title", "content": "natural wording", "tone": "Good"},
                    {"title": "section title", "content": "risk reminder", "tone": "Warn"}
                  ]
                }
                """;
    }

    private String userPrompt(String type, String title, Map<String, String> details, boolean thinking) {
        StringBuilder body = new StringBuilder();
        details.forEach((key, value) -> body.append("- ").append(key).append(": ").append(value).append('\n'));
        return "Scenario: " + title + "\n"
                + (thinking ? "First evaluate consent and safety boundaries, then provide final advice.\n" : "Provide clear advice directly.\n")
                + "Required output coverage:\n" + requiredOutputFor(type) + "\n"
                + "User details:\n" + body;
    }

    private String requiredOutputFor(String type) {
        return switch (type) {
            case "date_plan" -> "date rhythm, location/route, topic preparation, emergency backup plan, safety reminder.";
            case "topic_card" -> "topic title, opening line, follow-up expansion, what to do if the other person is not interested, risk reminder.";
            case "review" -> "positive signals, risk signals, relationship judgment, next-step strategy, saved review note. Avoid absolute conclusions.";
            case "after_message" -> "safe-arrival message, light continuation message, conservative version, what not to send, timing.";
            case "live_help", "after_dinner", "cold_moment", "choice_help", "boundary_progress", "physical_boundary", "confession_check", "message_silence" ->
                    "next action, what to say, observe the other person's reaction, backup transition, safety boundary.";
            default -> "next action, what to say, what to avoid, safety reminder.";
        };
    }

    private String modelNameFor(OfficialModelService.OfficialModel officialModel, boolean thinking) {
        String name = officialModel.modelName() == null || officialModel.modelName().isBlank()
                ? properties.getAi().getModel()
                : officialModel.modelName().trim();
        if (thinking && officialModel.thinkingModelName() != null && !officialModel.thinkingModelName().isBlank()) {
            return officialModel.thinkingModelName().trim();
        }
        String lower = name.toLowerCase();
        if (thinking && lower.equals("deepseek-chat")) {
            return "deepseek-reasoner";
        }
        if (thinking && lower.startsWith("deepseek") && !lower.contains("reasoner")) {
            return "deepseek-reasoner";
        }
        if (!thinking && lower.equals("deepseek-reasoner")) {
            return "deepseek-chat";
        }
        return name;
    }

    private String resolveModel(String requestedModel) {
        return requestedModel == null || requestedModel.isBlank() ? properties.getAi().getModel() : requestedModel.trim();
    }

    private String inputSummary(Map<String, String> details) {
        List<String> parts = new ArrayList<>();
        details.forEach((key, value) -> parts.add(key + ": " + value));
        return String.join("; ", parts);
    }

    private String extractJsonObject(String content) {
        String trimmed = content == null ? "" : content.trim();
        if (trimmed.startsWith("```json")) {
            trimmed = trimmed.substring("```json".length()).trim();
        } else if (trimmed.startsWith("```")) {
            trimmed = trimmed.substring("```".length()).trim();
        }
        if (trimmed.endsWith("```")) {
            trimmed = trimmed.substring(0, trimmed.length() - 3).trim();
        }
        int start = trimmed.indexOf('{');
        int end = trimmed.lastIndexOf('}');
        return start >= 0 && end > start ? trimmed.substring(start, end + 1) : trimmed;
    }

    private String toJson(AdvicePayload payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception error) {
            return payload.toString();
        }
    }

    private String trimTrailingSlash(String value) {
        String result = value == null || value.isBlank() ? "https://api.openai.com/v1" : value.trim();
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private record AdvicePayload(String title, String inputSummary, List<Dtos.SectionDto> sections) {
    }
}
