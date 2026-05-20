package com.datenocold.server.audit;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.datenocold.server.api.Dtos;
import com.datenocold.server.data.entity.AuditEventEntity;
import com.datenocold.server.data.mapper.AuditEventMapper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class AuditService {
    private final AuditEventMapper auditEventMapper;

    public AuditService(AuditEventMapper auditEventMapper) {
        this.auditEventMapper = auditEventMapper;
    }

    public void record(String userId, String eventType, String riskLevel, String reason, String input) {
        AuditEventEntity entity = new AuditEventEntity();
        entity.setId(UUID.randomUUID().toString());
        entity.setUserId(safe(userId));
        entity.setEventType(eventType);
        entity.setRiskLevel(riskLevel);
        entity.setReason(safe(reason));
        entity.setInputDigest(digest(input));
        entity.setCreatedAt(LocalDateTime.now());
        auditEventMapper.insert(entity);
    }

    public List<Dtos.AuditEventDto> list(int limit) {
        int actualLimit = Math.max(1, Math.min(limit, 500));
        return auditEventMapper.selectList(new LambdaQueryWrapper<AuditEventEntity>()
                        .orderByDesc(AuditEventEntity::getCreatedAt)
                        .last("LIMIT " + actualLimit))
                .stream()
                .map(this::toDto)
                .toList();
    }

    private Dtos.AuditEventDto toDto(AuditEventEntity entity) {
        return new Dtos.AuditEventDto(
                entity.getId(),
                entity.getUserId(),
                entity.getEventType(),
                entity.getRiskLevel(),
                entity.getReason(),
                entity.getInputDigest(),
                toInstant(entity.getCreatedAt())
        );
    }

    private Instant toInstant(LocalDateTime time) {
        return time == null ? Instant.EPOCH : time.toInstant(ZoneOffset.UTC);
    }

    private String digest(String input) {
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] bytes = sha256.digest(safe(input).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (Exception error) {
            return "digest-error";
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
