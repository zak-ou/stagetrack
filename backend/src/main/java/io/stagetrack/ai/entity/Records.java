package io.stagetrack.ai.entity;

import com.fasterxml.jackson.annotation.JsonRawValue;
import java.util.UUID;
import java.time.Instant;

public final class Records {
    private Records() {}
    public record AiAnalysis(UUID id,UUID userId,UUID jobOfferId,UUID documentVersionId,String type,
        @JsonRawValue String result,String provider,String model,String promptVersion,Instant createdAt) {}
    public record AiGeneration(UUID id,UUID userId,UUID applicationId,String type,String content,String language,
        Instant createdAt,Instant updatedAt) {}
    public record AiConversation(UUID id,UUID userId,String title,boolean interview,UUID jobOfferId,
        UUID applicationId,String difficulty,String category,Instant createdAt,Instant updatedAt) {}
    public record AiMessage(UUID id,UUID conversationId,String role,String content,Instant createdAt) {}
    public record AiUsage(UUID id,UUID userId,String feature,String provider,String model,Integer inputTokens,
        Integer outputTokens,String status,Instant createdAt) {}
}
