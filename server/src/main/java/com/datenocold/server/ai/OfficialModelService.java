package com.datenocold.server.ai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.datenocold.server.api.Dtos;
import com.datenocold.server.config.ServerProperties;
import com.datenocold.server.data.entity.OfficialModelConfigEntity;
import com.datenocold.server.data.mapper.OfficialModelConfigMapper;
import com.datenocold.server.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class OfficialModelService {
    private final OfficialModelConfigMapper mapper;
    private final ServerProperties properties;

    public OfficialModelService(OfficialModelConfigMapper mapper, ServerProperties properties) {
        this.mapper = mapper;
        this.properties = properties;
    }

    @Transactional
    public List<Dtos.OfficialModelDto> publicModels() {
        ensureSeedModels();
        return mapper.selectList(baseQuery().eq(OfficialModelConfigEntity::getEnabled, true))
                .stream()
                .map(this::toPublicDto)
                .toList();
    }

    @Transactional
    public List<Dtos.AdminModelConfigDto> adminModels() {
        ensureSeedModels();
        return mapper.selectList(baseQuery())
                .stream()
                .map(this::toAdminDto)
                .toList();
    }

    @Transactional
    public Dtos.AdminModelConfigDto save(Dtos.SaveModelConfigRequest request) {
        ensureSeedModels();
        String id = trim(request.id()).isBlank() ? UUID.randomUUID().toString() : trim(request.id());
        OfficialModelConfigEntity existing = mapper.selectById(id);
        LocalDateTime now = LocalDateTime.now();
        OfficialModelConfigEntity entity = existing == null ? new OfficialModelConfigEntity() : existing;
        if (existing == null) {
            entity.setId(id);
            entity.setCreatedAt(now);
            entity.setApiKey("");
        }
        entity.setDisplayName(required(request.displayName(), "MODEL_DISPLAY_NAME_REQUIRED"));
        entity.setBaseUrl(trimTrailingSlash(required(request.baseUrl(), "MODEL_BASE_URL_REQUIRED")));
        entity.setModelName(required(request.modelName(), "MODEL_NAME_REQUIRED"));
        entity.setThinkingModelName(trim(request.thinkingModelName()));
        entity.setSupportsThinking(Boolean.TRUE.equals(request.supportsThinking()));
        entity.setCreditCost(Math.max(1, request.creditCost() == null ? 1 : request.creditCost()));
        entity.setEnabled(!Boolean.FALSE.equals(request.enabled()));
        entity.setDescription(trim(request.description()));
        entity.setSortOrder(request.sortOrder() == null ? 100 : request.sortOrder());
        entity.setUpdatedAt(now);
        String newApiKey = trim(request.apiKey());
        if (!newApiKey.isBlank()) {
            entity.setApiKey(newApiKey);
        }
        if (entity.getSupportsThinking() && trim(entity.getThinkingModelName()).isBlank()) {
            entity.setThinkingModelName(inferThinkingModel(entity.getModelName()));
        }
        if (existing == null) {
            mapper.insert(entity);
        } else {
            mapper.updateById(entity);
        }
        return toAdminDto(entity);
    }

    @Transactional
    public void delete(String id) {
        ensureSeedModels();
        mapper.deleteById(id);
    }

    @Transactional
    public OfficialModel requireEnabledModel(String requested) {
        ensureSeedModels();
        String key = trim(requested);
        OfficialModelConfigEntity entity = mapper.selectList(baseQuery().eq(OfficialModelConfigEntity::getEnabled, true))
                .stream()
                .filter(model -> key.isBlank()
                        || model.getId().equalsIgnoreCase(key)
                        || model.getModelName().equalsIgnoreCase(key))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "OFFICIAL_MODEL_NOT_FOUND", "Official model does not exist or is disabled."));
        return toOfficialModel(entity);
    }

    @Transactional
    public OfficialModel requireAnyModel(String requested) {
        ensureSeedModels();
        String key = trim(requested);
        OfficialModelConfigEntity entity = mapper.selectList(baseQuery())
                .stream()
                .filter(model -> key.isBlank()
                        || model.getId().equalsIgnoreCase(key)
                        || model.getModelName().equalsIgnoreCase(key))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "OFFICIAL_MODEL_NOT_FOUND", "Official model does not exist."));
        return toOfficialModel(entity);
    }

    private void ensureSeedModels() {
        if (mapper.selectCount(null) > 0) {
            return;
        }
        insertSeed("deepseek-chat", "DeepSeek Chat", properties.getAi().getBaseUrl(), "deepseek-chat", "deepseek-reasoner", true, 2, 10,
                "Balanced official model for everyday advice.");
        insertSeed("gpt-4o-mini", "GPT-4o mini", properties.getAi().getBaseUrl(), "gpt-4o-mini", "", false, 3, 20,
                "Fast official model for stable structured suggestions.");
        insertSeed("qwen-plus", "Qwen Plus", properties.getAi().getBaseUrl(), "qwen-plus", "qwen-plus", true, 2, 30,
                "Chinese-first official model option.");
    }

    private void insertSeed(
            String id,
            String displayName,
            String baseUrl,
            String modelName,
            String thinkingModelName,
            boolean supportsThinking,
            int creditCost,
            int sortOrder,
            String description
    ) {
        LocalDateTime now = LocalDateTime.now();
        OfficialModelConfigEntity entity = new OfficialModelConfigEntity();
        entity.setId(id);
        entity.setDisplayName(displayName);
        entity.setBaseUrl(trimTrailingSlash(baseUrl));
        entity.setModelName(modelName);
        entity.setThinkingModelName(thinkingModelName);
        entity.setApiKey(properties.getAi().getApiKey() == null ? "" : properties.getAi().getApiKey());
        entity.setSupportsThinking(supportsThinking);
        entity.setCreditCost(creditCost);
        entity.setEnabled(true);
        entity.setDescription(description);
        entity.setSortOrder(sortOrder);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        mapper.insert(entity);
    }

    private OfficialModel toOfficialModel(OfficialModelConfigEntity entity) {
        String apiKey = trim(entity.getApiKey());
        return new OfficialModel(
                entity.getId(),
                trimTrailingSlash(entity.getBaseUrl()),
                entity.getModelName(),
                entity.getThinkingModelName(),
                apiKey,
                Boolean.TRUE.equals(entity.getSupportsThinking()),
                entity.getCreditCost() == null ? 1 : entity.getCreditCost()
        );
    }

    private Dtos.OfficialModelDto toPublicDto(OfficialModelConfigEntity entity) {
        return new Dtos.OfficialModelDto(
                entity.getId(),
                entity.getModelName(),
                entity.getDisplayName(),
                Boolean.TRUE.equals(entity.getSupportsThinking()),
                entity.getCreditCost() == null ? 1 : entity.getCreditCost(),
                entity.getDescription()
        );
    }

    private Dtos.AdminModelConfigDto toAdminDto(OfficialModelConfigEntity entity) {
        String apiKey = trim(entity.getApiKey());
        return new Dtos.AdminModelConfigDto(
                entity.getId(),
                entity.getDisplayName(),
                entity.getBaseUrl(),
                entity.getModelName(),
                entity.getThinkingModelName(),
                Boolean.TRUE.equals(entity.getSupportsThinking()),
                entity.getCreditCost() == null ? 1 : entity.getCreditCost(),
                Boolean.TRUE.equals(entity.getEnabled()),
                entity.getDescription(),
                entity.getSortOrder() == null ? 100 : entity.getSortOrder(),
                !apiKey.isBlank(),
                previewKey(apiKey),
                entity.getUpdatedAt()
        );
    }

    private LambdaQueryWrapper<OfficialModelConfigEntity> baseQuery() {
        return new LambdaQueryWrapper<OfficialModelConfigEntity>()
                .orderByAsc(OfficialModelConfigEntity::getSortOrder)
                .orderByAsc(OfficialModelConfigEntity::getDisplayName);
    }

    private String inferThinkingModel(String modelName) {
        String model = trim(modelName);
        String lower = model.toLowerCase();
        if (lower.equals("deepseek-chat") || (lower.startsWith("deepseek") && !lower.contains("reasoner"))) {
            return "deepseek-reasoner";
        }
        return model;
    }

    private String previewKey(String apiKey) {
        if (apiKey.isBlank()) {
            return "";
        }
        if (apiKey.length() <= 8) {
            return "****";
        }
        return apiKey.substring(0, 4) + "..." + apiKey.substring(apiKey.length() - 4);
    }

    private String required(String value, String code) {
        String result = trim(value);
        if (result.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, code, "Model configuration is incomplete.");
        }
        return result;
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private String trimTrailingSlash(String value) {
        String result = trim(value).isBlank() ? "https://api.openai.com/v1" : trim(value);
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    public record OfficialModel(
            String id,
            String baseUrl,
            String modelName,
            String thinkingModelName,
            String apiKey,
            boolean supportsThinking,
            int creditCost
    ) {
    }
}
