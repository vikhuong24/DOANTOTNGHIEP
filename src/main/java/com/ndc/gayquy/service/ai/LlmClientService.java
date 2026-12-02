package com.ndc.gayquy.service.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.config.AiProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
public class LlmClientService {

    private final AiProperties aiProperties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public LlmClientService(AiProperties aiProperties, ObjectMapper objectMapper) {
        this.aiProperties = aiProperties;
        this.objectMapper = objectMapper;
        this.restClient = buildRestClient(aiProperties.getTimeoutMs());
    }

    private RestClient buildRestClient(int timeoutMs) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(timeoutMs);
        requestFactory.setReadTimeout(timeoutMs);
        return RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    /**
     * Gọi Gemini API với System Instruction và danh sách lượt hội thoại, yêu cầu trả về text hoặc JSON.
     */
    public String generateContent(String systemInstruction, List<Map<String, Object>> contents, boolean expectJson) {
        String apiKey = aiProperties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Chưa cấu hình biến môi trường APP_AI_API_KEY cho Gemini API");
            throw new AppException(ErrorCode.AI_NOT_CONFIGURED);
        }

        Map<String, Object> generationConfig = new HashMap<>();
        generationConfig.put("maxOutputTokens", aiProperties.getMaxOutputTokens());
        generationConfig.put("temperature", expectJson ? 0.3 : 0.4);
        if (expectJson) {
            generationConfig.put("responseMimeType", "application/json");
        }

        Map<String, Object> body = new HashMap<>();
        body.put("system_instruction", Map.of(
                "parts", List.of(Map.of("text", systemInstruction))
        ));
        body.put("contents", contents);
        body.put("generationConfig", generationConfig);

        List<String> candidateModels = buildCandidateModels();
        AppException lastException = null;

        for (String modelName : candidateModels) {
            String url = String.format("%s/models/%s:generateContent",
                    aiProperties.getBaseUrl().replaceAll("/+$", ""),
                    modelName);
            try {
                String rawResponse = restClient.post()
                        .uri(url)
                        .header("x-goog-api-key", apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(String.class);

                return extractCandidateText(rawResponse);
            } catch (HttpClientErrorException ex) {
                int status = ex.getStatusCode().value();
                String responseBody = ex.getResponseBodyAsString();
                log.warn("Model [{}] gặp lỗi HTTP {}: {}", modelName, status, responseBody);
                if (status == 401 || status == 403 || (status == 400 && responseBody != null && responseBody.contains("API_KEY_INVALID"))) {
                    throw new AppException(ErrorCode.AI_NOT_CONFIGURED, "Khóa truy cập Gemini API không hợp lệ hoặc không có quyền.");
                }
                if (status == 429) {
                    lastException = new AppException(ErrorCode.AI_RATE_LIMITED, "Dịch vụ AI đang vượt hạn mức gọi, vui lòng thử lại sau ít phút.");
                } else {
                    lastException = new AppException(ErrorCode.AI_SERVICE_UNAVAILABLE);
                }
            } catch (HttpServerErrorException ex) {
                log.warn("Model [{}] quá tải/lỗi máy chủ HTTP {}: {}", modelName, ex.getStatusCode().value(), ex.getResponseBodyAsString());
                lastException = new AppException(ErrorCode.AI_SERVICE_UNAVAILABLE);
            } catch (ResourceAccessException ex) {
                log.warn("Model [{}] mất kết nối hoặc timeout: {}", modelName, ex.getMessage());
                lastException = new AppException(ErrorCode.AI_SERVICE_UNAVAILABLE);
            } catch (AppException ex) {
                lastException = ex;
            } catch (Exception ex) {
                log.error("Lỗi không xác định khi gọi model [{}]: {}", modelName, ex.getMessage());
                lastException = new AppException(ErrorCode.AI_SERVICE_UNAVAILABLE);
            }
        }

        throw lastException != null ? lastException : new AppException(ErrorCode.AI_SERVICE_UNAVAILABLE);
    }

    private List<String> buildCandidateModels() {
        Set<String> models = new LinkedHashSet<>();
        if (aiProperties.getModel() != null && !aiProperties.getModel().isBlank()) {
            models.add(aiProperties.getModel().trim());
        }
        if (aiProperties.getFallbackModels() != null) {
            for (String fb : aiProperties.getFallbackModels()) {
                if (fb != null && !fb.isBlank()) {
                    models.add(fb.trim());
                }
            }
        }
        return new ArrayList<>(models);
    }

    private String extractCandidateText(String rawResponse) {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new AppException(ErrorCode.AI_INVALID_RESPONSE);
        }
        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode candidates = root.path("candidates");
            if (!candidates.isArray() || candidates.isEmpty()) {
                log.warn("Gemini trả về danh sách candidates rỗng");
                throw new AppException(ErrorCode.AI_INVALID_RESPONSE);
            }
            JsonNode parts = candidates.get(0).path("content").path("parts");
            if (!parts.isArray() || parts.isEmpty()) {
                throw new AppException(ErrorCode.AI_INVALID_RESPONSE);
            }
            String text = parts.get(0).path("text").asText("");
            if (text.isBlank()) {
                throw new AppException(ErrorCode.AI_INVALID_RESPONSE);
            }
            return text.trim();
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Không thể phân tích JSON phản hồi từ Gemini: {}", ex.getMessage());
            throw new AppException(ErrorCode.AI_INVALID_RESPONSE);
        }
    }

    /**
     * Loại bỏ markdown code fence (```json ... ```) nếu mô hình trả về kèm định dạng markdown.
     */
    public String stripMarkdownJsonFence(String text) {
        if (text == null) return "";
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceFirst("^```(?:json)?\\s*", "");
            trimmed = trimmed.replaceFirst("\\s*```$", "");
        }
        return trimmed.trim();
    }
}
