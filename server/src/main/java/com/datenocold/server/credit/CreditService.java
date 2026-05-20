package com.datenocold.server.credit;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.datenocold.server.api.Dtos;
import com.datenocold.server.config.ServerProperties;
import com.datenocold.server.data.entity.UserCreditEntity;
import com.datenocold.server.data.mapper.UserCreditMapper;
import com.datenocold.server.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class CreditService {
    private final UserCreditMapper userCreditMapper;
    private final ServerProperties properties;

    public CreditService(UserCreditMapper userCreditMapper, ServerProperties properties) {
        this.userCreditMapper = userCreditMapper;
        this.properties = properties;
    }

    @Transactional
    public int balance(String userId) {
        return getOrCreate(userId).getBalance();
    }

    @Transactional
    public void ensureEnough(String userId, int cost) {
        int balance = balance(userId);
        if (balance < cost) {
            throw new ApiException(HttpStatus.PAYMENT_REQUIRED, "INSUFFICIENT_CREDITS", "积分不足，请购买积分或切换到自定义三方 API。");
        }
    }

    @Transactional
    public int consume(String userId, int cost) {
        UserCreditEntity entity = getOrCreate(userId);
        int current = entity.getBalance() == null ? 0 : entity.getBalance();
        if (current < cost) {
            throw new ApiException(HttpStatus.PAYMENT_REQUIRED, "INSUFFICIENT_CREDITS", "积分不足，请购买积分或切换到自定义三方 API。");
        }
        int next = current - cost;
        userCreditMapper.update(
                null,
                new LambdaUpdateWrapper<UserCreditEntity>()
                        .eq(UserCreditEntity::getUserId, userId)
                        .set(UserCreditEntity::getBalance, next)
                        .set(UserCreditEntity::getUpdatedAt, LocalDateTime.now())
        );
        return next;
    }

    @Transactional
    public Dtos.CreditBalanceDto grant(String userId, int amount) {
        if (amount <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CREDIT_AMOUNT", "Credit amount must be greater than zero.");
        }
        UserCreditEntity entity = getOrCreate(userId);
        int next = (entity.getBalance() == null ? 0 : entity.getBalance()) + amount;
        userCreditMapper.update(
                null,
                new LambdaUpdateWrapper<UserCreditEntity>()
                        .eq(UserCreditEntity::getUserId, userId)
                        .set(UserCreditEntity::getBalance, next)
                        .set(UserCreditEntity::getUpdatedAt, LocalDateTime.now())
        );
        return new Dtos.CreditBalanceDto(userId, next);
    }

    private UserCreditEntity getOrCreate(String userId) {
        UserCreditEntity existing = userCreditMapper.selectById(userId);
        if (existing != null) {
            return existing;
        }
        UserCreditEntity entity = new UserCreditEntity();
        entity.setUserId(userId);
        entity.setBalance(properties.getCredit().getInitialBalance());
        entity.setUpdatedAt(LocalDateTime.now());
        userCreditMapper.insert(entity);
        return entity;
    }
}
