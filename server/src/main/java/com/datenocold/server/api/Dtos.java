package com.datenocold.server.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class Dtos {
    private Dtos() {
    }

    public record UserProfileDto(
            String userId,
            String nickname,
            String datingStyle,
            String city,
            String preferredTone,
            String membershipStatus,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record UpsertUserProfileRequest(
            @NotBlank String nickname,
            @NotBlank String datingStyle,
            String city,
            @NotBlank String preferredTone
    ) {
    }

    public record PersonProfileDto(
            String id,
            String userId,
            String alias,
            String relationshipStage,
            String personalityTags,
            String likes,
            String dislikes,
            String talkedTopics,
            String nextTopics,
            String notes,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record UpsertPersonProfileRequest(
            @NotBlank String alias,
            @NotBlank String relationshipStage,
            String personalityTags,
            String likes,
            String dislikes,
            String talkedTopics,
            String nextTopics,
            String notes
    ) {
    }

    public record DateRecordDto(
            String id,
            String userId,
            String personId,
            String personAlias,
            String location,
            String resultSummary,
            String nextAction,
            Instant createdAt
    ) {
    }

    public record CreateDateRecordRequest(
            String personId,
            @NotBlank String personAlias,
            String location,
            @NotBlank String resultSummary,
            String nextAction
    ) {
    }

    public record FavoriteDto(
            String id,
            String userId,
            String targetType,
            String title,
            String content,
            Instant createdAt
    ) {
    }

    public record CreateFavoriteRequest(
            @NotBlank String targetType,
            @NotBlank String title,
            @NotBlank String content
    ) {
    }

    public record GenerationDto(
            String id,
            String userId,
            String type,
            String title,
            String inputSummary,
            String outputContent,
            boolean favorite,
            Instant createdAt
    ) {
    }

    public record SectionDto(
            @NotBlank String title,
            @NotBlank String content,
            String tone
    ) {
    }

    public record AiAdviceResponse(
            String generationId,
            String type,
            String title,
            String inputSummary,
            List<SectionDto> sections,
            String source,
            int quotaRemaining,
            int creditsRemaining
    ) {
    }

    public record GenerateAdviceRequest(
            @NotBlank String userId,
            @NotBlank String type,
            @NotBlank String title,
            @NotEmpty Map<String, String> details,
            String model,
            Boolean thinkingEnabled
    ) {
    }

    public record ValidateModelRequest(
            @NotBlank String userId,
            @NotBlank String model,
            Boolean thinkingEnabled
    ) {
    }

    public record ValidateModelResponse(
            boolean ok,
            String model,
            boolean thinkingEnabled,
            String message
    ) {
    }

    public record OfficialModelDto(
            String id,
            String name,
            String displayName,
            boolean supportsThinking,
            int creditCost,
            String description
    ) {
    }

    public record ModelCatalogResponse(
            List<OfficialModelDto> models,
            int creditBalance
    ) {
    }

    public record CreditBalanceDto(
            String userId,
            int balance
    ) {
    }

    public record GrantCreditRequest(
            @NotBlank String userId,
            @Positive int amount,
            String reason
    ) {
    }

    public record AdminModelConfigDto(
            String id,
            String displayName,
            String baseUrl,
            String modelName,
            String thinkingModelName,
            boolean supportsThinking,
            int creditCost,
            boolean enabled,
            String description,
            int sortOrder,
            boolean apiKeyConfigured,
            String apiKeyPreview,
            LocalDateTime updatedAt
    ) {
    }

    public record SaveModelConfigRequest(
            String id,
            @NotBlank String displayName,
            @NotBlank String baseUrl,
            @NotBlank String modelName,
            String thinkingModelName,
            String apiKey,
            Boolean supportsThinking,
            @Positive Integer creditCost,
            Boolean enabled,
            String description,
            Integer sortOrder
    ) {
    }

    public record AuditEventDto(
            String id,
            String userId,
            String eventType,
            String riskLevel,
            String reason,
            String inputDigest,
            Instant createdAt
    ) {
    }

    public record AdminAuditResponse(
            List<AuditEventDto> events
    ) {
    }

    public record ErrorResponse(
            String code,
            String message
    ) {
    }
}
