package io.stagetrack.ai.provider;

import com.fasterxml.jackson.databind.JsonNode;
import io.stagetrack.ai.config.AiConfig.Vendor;

public interface AIProvider {
    record Completion(String json,Integer inputTokens,Integer outputTokens) {}
    Vendor vendor();
    Completion complete(String instructions,String data,JsonNode schema);
}
