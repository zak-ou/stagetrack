package io.stagetrack.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.*;
import java.net.URI;

@Configuration
@EnableConfigurationProperties(AiConfig.Settings.class)
public class AiConfig {
    public enum Vendor { OLLAMA, GROQ, GEMINI, OPENAI, OPENROUTER }

    @ConfigurationProperties("ai")
    @Validated
    public record Settings(@NotNull Vendor provider,@NotBlank @Size(max=160) String model,
        @NotNull URI endpoint,String apiKey,@Min(1) @Max(180) int timeoutSeconds,
        @Min(64) @Max(8192) int maxTokens,@Min(1) int dailyLimit) {
        @Override public String toString(){return provider+" / "+model;}
    }
}
