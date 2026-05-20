package com.datenocold.server.data.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("person_profile")
public class PersonProfileEntity {
    @TableId
    private String id;
    private String userId;
    private String alias;
    private String relationshipStage;
    private String personalityTags;
    @TableField("likes_text")
    private String likes;
    @TableField("dislikes_text")
    private String dislikes;
    private String talkedTopics;
    private String nextTopics;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getAlias() {
        return alias;
    }

    public void setAlias(String alias) {
        this.alias = alias;
    }

    public String getRelationshipStage() {
        return relationshipStage;
    }

    public void setRelationshipStage(String relationshipStage) {
        this.relationshipStage = relationshipStage;
    }

    public String getPersonalityTags() {
        return personalityTags;
    }

    public void setPersonalityTags(String personalityTags) {
        this.personalityTags = personalityTags;
    }

    public String getLikes() {
        return likes;
    }

    public void setLikes(String likes) {
        this.likes = likes;
    }

    public String getDislikes() {
        return dislikes;
    }

    public void setDislikes(String dislikes) {
        this.dislikes = dislikes;
    }

    public String getTalkedTopics() {
        return talkedTopics;
    }

    public void setTalkedTopics(String talkedTopics) {
        this.talkedTopics = talkedTopics;
    }

    public String getNextTopics() {
        return nextTopics;
    }

    public void setNextTopics(String nextTopics) {
        this.nextTopics = nextTopics;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
