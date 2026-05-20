package com.datenocold.server.data;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.datenocold.server.api.Dtos;
import com.datenocold.server.data.entity.AiGenerationEntity;
import com.datenocold.server.data.entity.DateRecordEntity;
import com.datenocold.server.data.entity.FavoriteEntity;
import com.datenocold.server.data.entity.PersonProfileEntity;
import com.datenocold.server.data.entity.UserProfileEntity;
import com.datenocold.server.data.mapper.AiGenerationMapper;
import com.datenocold.server.data.mapper.DateRecordMapper;
import com.datenocold.server.data.mapper.FavoriteMapper;
import com.datenocold.server.data.mapper.PersonProfileMapper;
import com.datenocold.server.data.mapper.UserProfileMapper;
import com.datenocold.server.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
public class UserDataService {
    private static final String DEFAULT_NICKNAME = "User";
    private static final String DEFAULT_DATING_STYLE = "Sincere and direct";
    private static final String DEFAULT_TONE = "Natural, respectful, low pressure";
    private static final String DEFAULT_RELATIONSHIP_STAGE = "Unknown";

    private final UserProfileMapper userProfileMapper;
    private final PersonProfileMapper personProfileMapper;
    private final DateRecordMapper dateRecordMapper;
    private final AiGenerationMapper aiGenerationMapper;
    private final FavoriteMapper favoriteMapper;

    public UserDataService(
            UserProfileMapper userProfileMapper,
            PersonProfileMapper personProfileMapper,
            DateRecordMapper dateRecordMapper,
            AiGenerationMapper aiGenerationMapper,
            FavoriteMapper favoriteMapper
    ) {
        this.userProfileMapper = userProfileMapper;
        this.personProfileMapper = personProfileMapper;
        this.dateRecordMapper = dateRecordMapper;
        this.aiGenerationMapper = aiGenerationMapper;
        this.favoriteMapper = favoriteMapper;
    }

    @Transactional
    public Dtos.UserProfileDto getOrCreateUser(String userId) {
        UserProfileEntity existing = userProfileMapper.selectById(userId);
        if (existing != null) {
            return toDto(existing);
        }

        LocalDateTime now = LocalDateTime.now();
        UserProfileEntity entity = new UserProfileEntity();
        entity.setUserId(userId);
        entity.setNickname(DEFAULT_NICKNAME);
        entity.setDatingStyle(DEFAULT_DATING_STYLE);
        entity.setCity("");
        entity.setPreferredTone(DEFAULT_TONE);
        entity.setMembershipStatus("FREE");
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        userProfileMapper.insert(entity);
        return toDto(entity);
    }

    @Transactional
    public Dtos.UserProfileDto updateUser(String userId, Dtos.UpsertUserProfileRequest request) {
        getOrCreateUser(userId);
        UserProfileEntity entity = userProfileMapper.selectById(userId);
        entity.setNickname(valueOrDefault(request.nickname(), DEFAULT_NICKNAME));
        entity.setDatingStyle(valueOrDefault(request.datingStyle(), DEFAULT_DATING_STYLE));
        entity.setCity(valueOrDefault(request.city(), ""));
        entity.setPreferredTone(valueOrDefault(request.preferredTone(), DEFAULT_TONE));
        entity.setUpdatedAt(LocalDateTime.now());
        userProfileMapper.updateById(entity);
        return toDto(entity);
    }

    public List<Dtos.PersonProfileDto> people(String userId, String keyword) {
        getOrCreateUser(userId);
        LambdaQueryWrapper<PersonProfileEntity> wrapper = new LambdaQueryWrapper<PersonProfileEntity>()
                .eq(PersonProfileEntity::getUserId, userId)
                .orderByDesc(PersonProfileEntity::getUpdatedAt);
        if (notBlank(keyword)) {
            wrapper.and(w -> w
                    .like(PersonProfileEntity::getAlias, keyword)
                    .or().like(PersonProfileEntity::getRelationshipStage, keyword)
                    .or().like(PersonProfileEntity::getPersonalityTags, keyword)
                    .or().like(PersonProfileEntity::getLikes, keyword)
                    .or().like(PersonProfileEntity::getDislikes, keyword)
                    .or().like(PersonProfileEntity::getTalkedTopics, keyword)
                    .or().like(PersonProfileEntity::getNextTopics, keyword)
                    .or().like(PersonProfileEntity::getNotes, keyword));
        }
        return personProfileMapper.selectList(wrapper).stream().map(this::toDto).toList();
    }

    @Transactional
    public Dtos.PersonProfileDto savePerson(String userId, String id, Dtos.UpsertPersonProfileRequest request) {
        getOrCreateUser(userId);
        String actualId = valueOrDefault(id, UUID.randomUUID().toString());
        PersonProfileEntity entity = personProfileMapper.selectOne(new LambdaQueryWrapper<PersonProfileEntity>()
                .eq(PersonProfileEntity::getId, actualId)
                .eq(PersonProfileEntity::getUserId, userId));
        LocalDateTime now = LocalDateTime.now();
        boolean create = entity == null;
        if (create) {
            entity = new PersonProfileEntity();
            entity.setId(actualId);
            entity.setUserId(userId);
            entity.setCreatedAt(now);
        }
        entity.setAlias(request.alias());
        entity.setRelationshipStage(valueOrDefault(request.relationshipStage(), DEFAULT_RELATIONSHIP_STAGE));
        entity.setPersonalityTags(valueOrDefault(request.personalityTags(), ""));
        entity.setLikes(valueOrDefault(request.likes(), ""));
        entity.setDislikes(valueOrDefault(request.dislikes(), ""));
        entity.setTalkedTopics(valueOrDefault(request.talkedTopics(), ""));
        entity.setNextTopics(valueOrDefault(request.nextTopics(), ""));
        entity.setNotes(valueOrDefault(request.notes(), ""));
        entity.setUpdatedAt(now);
        if (create) {
            personProfileMapper.insert(entity);
        } else {
            personProfileMapper.updateById(entity);
        }
        return toDto(entity);
    }

    public void deletePerson(String userId, String id) {
        int rows = personProfileMapper.delete(new LambdaQueryWrapper<PersonProfileEntity>()
                .eq(PersonProfileEntity::getId, id)
                .eq(PersonProfileEntity::getUserId, userId));
        if (rows == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "PERSON_NOT_FOUND", "Person profile does not exist.");
        }
    }

    public Dtos.DateRecordDto addDateRecord(String userId, Dtos.CreateDateRecordRequest request) {
        getOrCreateUser(userId);
        DateRecordEntity entity = new DateRecordEntity();
        entity.setId(UUID.randomUUID().toString());
        entity.setUserId(userId);
        entity.setPersonId(valueOrDefault(request.personId(), ""));
        entity.setPersonAlias(request.personAlias());
        entity.setLocation(valueOrDefault(request.location(), ""));
        entity.setResultSummary(request.resultSummary());
        entity.setNextAction(valueOrDefault(request.nextAction(), ""));
        entity.setCreatedAt(LocalDateTime.now());
        dateRecordMapper.insert(entity);
        return toDto(entity);
    }

    public List<Dtos.DateRecordDto> dateRecords(String userId, String keyword) {
        getOrCreateUser(userId);
        LambdaQueryWrapper<DateRecordEntity> wrapper = new LambdaQueryWrapper<DateRecordEntity>()
                .eq(DateRecordEntity::getUserId, userId)
                .orderByDesc(DateRecordEntity::getCreatedAt)
                .last("LIMIT 200");
        if (notBlank(keyword)) {
            wrapper.and(w -> w
                    .like(DateRecordEntity::getPersonAlias, keyword)
                    .or().like(DateRecordEntity::getLocation, keyword)
                    .or().like(DateRecordEntity::getResultSummary, keyword)
                    .or().like(DateRecordEntity::getNextAction, keyword));
        }
        return dateRecordMapper.selectList(wrapper).stream().map(this::toDto).toList();
    }

    public void deleteDateRecord(String userId, String id) {
        dateRecordMapper.delete(new LambdaQueryWrapper<DateRecordEntity>()
                .eq(DateRecordEntity::getId, id)
                .eq(DateRecordEntity::getUserId, userId));
    }

    public Dtos.FavoriteDto addFavorite(String userId, Dtos.CreateFavoriteRequest request) {
        getOrCreateUser(userId);
        FavoriteEntity entity = new FavoriteEntity();
        entity.setId(UUID.randomUUID().toString());
        entity.setUserId(userId);
        entity.setTargetType(request.targetType());
        entity.setTitle(request.title());
        entity.setContent(request.content());
        entity.setCreatedAt(LocalDateTime.now());
        favoriteMapper.insert(entity);
        return toDto(entity);
    }

    public List<Dtos.FavoriteDto> favorites(String userId, String keyword) {
        getOrCreateUser(userId);
        LambdaQueryWrapper<FavoriteEntity> wrapper = new LambdaQueryWrapper<FavoriteEntity>()
                .eq(FavoriteEntity::getUserId, userId)
                .orderByDesc(FavoriteEntity::getCreatedAt)
                .last("LIMIT 200");
        if (notBlank(keyword)) {
            wrapper.and(w -> w
                    .like(FavoriteEntity::getTitle, keyword)
                    .or().like(FavoriteEntity::getContent, keyword)
                    .or().like(FavoriteEntity::getTargetType, keyword));
        }
        return favoriteMapper.selectList(wrapper).stream().map(this::toDto).toList();
    }

    public void deleteFavorite(String userId, String id) {
        favoriteMapper.delete(new LambdaQueryWrapper<FavoriteEntity>()
                .eq(FavoriteEntity::getId, id)
                .eq(FavoriteEntity::getUserId, userId));
    }

    public Dtos.GenerationDto addGeneration(String userId, String type, String title, String inputSummary, String outputContent) {
        getOrCreateUser(userId);
        AiGenerationEntity entity = new AiGenerationEntity();
        entity.setId(UUID.randomUUID().toString());
        entity.setUserId(userId);
        entity.setType(type);
        entity.setTitle(title);
        entity.setInputSummary(inputSummary);
        entity.setOutputContent(outputContent);
        entity.setFavorite(false);
        entity.setCreatedAt(LocalDateTime.now());
        aiGenerationMapper.insert(entity);
        return toDto(entity);
    }

    public List<Dtos.GenerationDto> generations(String userId, String keyword) {
        getOrCreateUser(userId);
        LambdaQueryWrapper<AiGenerationEntity> wrapper = new LambdaQueryWrapper<AiGenerationEntity>()
                .eq(AiGenerationEntity::getUserId, userId)
                .orderByDesc(AiGenerationEntity::getCreatedAt)
                .last("LIMIT 200");
        if (notBlank(keyword)) {
            wrapper.and(w -> w
                    .like(AiGenerationEntity::getType, keyword)
                    .or().like(AiGenerationEntity::getTitle, keyword)
                    .or().like(AiGenerationEntity::getInputSummary, keyword)
                    .or().like(AiGenerationEntity::getOutputContent, keyword));
        }
        return aiGenerationMapper.selectList(wrapper).stream().map(this::toDto).toList();
    }

    public void deleteGeneration(String userId, String id) {
        aiGenerationMapper.delete(new LambdaQueryWrapper<AiGenerationEntity>()
                .eq(AiGenerationEntity::getId, id)
                .eq(AiGenerationEntity::getUserId, userId));
    }

    @Transactional
    public void deleteUserData(String userId) {
        personProfileMapper.delete(new LambdaQueryWrapper<PersonProfileEntity>().eq(PersonProfileEntity::getUserId, userId));
        dateRecordMapper.delete(new LambdaQueryWrapper<DateRecordEntity>().eq(DateRecordEntity::getUserId, userId));
        favoriteMapper.delete(new LambdaQueryWrapper<FavoriteEntity>().eq(FavoriteEntity::getUserId, userId));
        aiGenerationMapper.delete(new LambdaQueryWrapper<AiGenerationEntity>().eq(AiGenerationEntity::getUserId, userId));
        userProfileMapper.deleteById(userId);
    }

    private Dtos.UserProfileDto toDto(UserProfileEntity entity) {
        return new Dtos.UserProfileDto(
                entity.getUserId(),
                entity.getNickname(),
                entity.getDatingStyle(),
                entity.getCity(),
                entity.getPreferredTone(),
                entity.getMembershipStatus(),
                toInstant(entity.getCreatedAt()),
                toInstant(entity.getUpdatedAt())
        );
    }

    private Dtos.PersonProfileDto toDto(PersonProfileEntity entity) {
        return new Dtos.PersonProfileDto(
                entity.getId(),
                entity.getUserId(),
                entity.getAlias(),
                entity.getRelationshipStage(),
                entity.getPersonalityTags(),
                entity.getLikes(),
                entity.getDislikes(),
                entity.getTalkedTopics(),
                entity.getNextTopics(),
                entity.getNotes(),
                toInstant(entity.getCreatedAt()),
                toInstant(entity.getUpdatedAt())
        );
    }

    private Dtos.DateRecordDto toDto(DateRecordEntity entity) {
        return new Dtos.DateRecordDto(
                entity.getId(),
                entity.getUserId(),
                entity.getPersonId(),
                entity.getPersonAlias(),
                entity.getLocation(),
                entity.getResultSummary(),
                entity.getNextAction(),
                toInstant(entity.getCreatedAt())
        );
    }

    private Dtos.FavoriteDto toDto(FavoriteEntity entity) {
        return new Dtos.FavoriteDto(
                entity.getId(),
                entity.getUserId(),
                entity.getTargetType(),
                entity.getTitle(),
                entity.getContent(),
                toInstant(entity.getCreatedAt())
        );
    }

    private Dtos.GenerationDto toDto(AiGenerationEntity entity) {
        return new Dtos.GenerationDto(
                entity.getId(),
                entity.getUserId(),
                entity.getType(),
                entity.getTitle(),
                entity.getInputSummary(),
                entity.getOutputContent(),
                Boolean.TRUE.equals(entity.getFavorite()),
                toInstant(entity.getCreatedAt())
        );
    }

    private Instant toInstant(LocalDateTime time) {
        return time == null ? Instant.EPOCH : time.toInstant(ZoneOffset.UTC);
    }

    private boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    private String valueOrDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
