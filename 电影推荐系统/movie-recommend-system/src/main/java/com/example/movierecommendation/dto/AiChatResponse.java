package com.example.movierecommendation.dto;

import lombok.Data;
import java.util.Map;

@Data
public class AiChatResponse {
    private String intent;
    private String replyText;
    private Map<String, Object> data;

    public AiChatResponse() {}

    public AiChatResponse(String intent, String replyText, Map<String, Object> data) {
        this.intent = intent;
        this.replyText = replyText;
        this.data = data;
    }

    public static AiChatResponse of(String intent, String replyText) {
        return new AiChatResponse(intent, replyText, null);
    }

    public static AiChatResponse of(String intent, String replyText, Map<String, Object> data) {
        return new AiChatResponse(intent, replyText, data);
    }
}
