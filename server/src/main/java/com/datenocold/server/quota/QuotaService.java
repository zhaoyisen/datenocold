package com.datenocold.server.quota;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.datenocold.server.config.ServerProperties;
import com.datenocold.server.data.entity.UsageQuotaEntity;
import com.datenocold.server.data.mapper.UsageQuotaMapper;
import com.datenocold.server.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class QuotaService {
    private final UsageQuotaMapper usageQuotaMapper;
    private final ServerProperties properties;

    public QuotaService(UsageQuotaMapper usageQuotaMapper, ServerProperties properties) {
        this.usageQuotaMapper = usageQuotaMapper;
        this.properties = properties;
    }

    @Transactional
    public int consume(String userId) {
        String day = LocalDate.now().toString();
        UsageQuotaEntity current = usageQuotaMapper.selectOne(new LambdaQueryWrapper<UsageQuotaEntity>()
                .eq(UsageQuotaEntity::getUserId, userId)
                .eq(UsageQuotaEntity::getDayKey, day));
        int used = current == null || current.getUsedCount() == null ? 0 : current.getUsedCount();
        int limit = properties.getQuota().getFreeDailyLimit();
        if (used >= limit) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "QUOTA_EXCEEDED", "Daily AI generation quota has been used.");
        }
        if (current == null) {
            UsageQuotaEntity entity = new UsageQuotaEntity();
            entity.setUserId(userId);
            entity.setDayKey(day);
            entity.setUsedCount(1);
            usageQuotaMapper.insert(entity);
        } else {
            usageQuotaMapper.update(
                    null,
                    new LambdaUpdateWrapper<UsageQuotaEntity>()
                            .eq(UsageQuotaEntity::getUserId, userId)
                            .eq(UsageQuotaEntity::getDayKey, day)
                            .set(UsageQuotaEntity::getUsedCount, used + 1)
            );
        }
        return Math.max(0, limit - used - 1);
    }
}
