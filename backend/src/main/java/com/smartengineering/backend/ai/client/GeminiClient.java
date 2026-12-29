package com.smartengineering.backend.ai.client;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public interface GeminiClient {

    boolean isReady();

    String modelName();

    GeminiResponse generate(GeminiRequest request);

    record GeminiRequest(
            String systemInstruction,
            List<ChatTurn> turns,
            JsonNode responseSchema,
            Double temperature,
            Integer maxOutputTokens) {

        public static GeminiRequest structured(
                String systemInstruction,
                String userPrompt,
                JsonNode responseSchema,
                double temperature) {
            return new GeminiRequest(
                    systemInstruction,
                    List.of(new ChatTurn("user", userPrompt)),
                    responseSchema,
                    temperature,
                    null
            );
        }

        public static GeminiRequest chat(
                String systemInstruction,
                List<ChatTurn> turns,
                double temperature) {
            return new GeminiRequest(
                    systemInstruction,
                    List.copyOf(turns),
                    null,
                    temperature,
                    null
            );
        }
    }

    record ChatTurn(String role, String text) {
    }

    record GeminiResponse(
            String text,
            String modelName,
            Integer promptTokens,
            Integer outputTokens) {
    }
}
