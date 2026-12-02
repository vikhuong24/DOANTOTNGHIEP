package com.ndc.gayquy.dto.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Phản hồi từ Trợ lý AI")
public class AiChatResponse {

    @Schema(description = "Nội dung trả lời của AI")
    private String traLoi;

    @Schema(description = "Thời gian phản hồi")
    private LocalDateTime thoiGian;

    @Schema(description = "Các câu hỏi gợi ý tiếp theo")
    private List<String> goiYTiepTheo;
}
