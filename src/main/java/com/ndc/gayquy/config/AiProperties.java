package com.ndc.gayquy.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "app.ai")
public class AiProperties {

    private String apiKey = "";
    private String model = "gemini-flash-lite-latest";
    private List<String> fallbackModels = new ArrayList<>(List.of(
            "gemini-3.1-flash-lite",
            "gemini-3.8-flash",
            "gemini-flash-latest",
            "gemma-4-26b-a4b-it"
    ));
    private String baseUrl = "https://generativelanguage.googleapis.com/v1beta";
    private int timeoutMs = 20000;
    private int maxOutputTokens = 1500;
    private int rateLimitPerMinute = 20;
}
