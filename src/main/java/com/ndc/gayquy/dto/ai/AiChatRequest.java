package com.ndc.gayquy.dto.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu gửi câu hỏi tới Trợ lý AI")
public class AiChatRequest {

    @Schema(description = "Nội dung câu hỏi hiện tại của người dùng", example = "Tôi đã đóng góp tổng cộng bao nhiêu tiền?")
    @NotBlank(message = "Tin nhắn không được để trống")
    @Size(max = 1000, message = "Tin nhắn tối đa 1000 ký tự")
    private String tinNhan;

    @Schema(description = "Lịch sử hội thoại gần nhất từ Frontend (tối đa 6 lượt, chỉ dùng bổ sung ngữ cảnh)")
    @Size(max = 6, message = "Lịch sử gần nhất tối đa 6 phần tử")
    @Valid
    private List<ChatHistoryItem> lichSuGanNhat;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ChatHistoryItem {

        @Schema(description = "Người gửi: USER hoặc AI", example = "USER")
        @NotBlank(message = "Người gửi trong lịch sử không được để trống")
        @Pattern(regexp = "^(?i)(USER|AI|ASSISTANT)$", message = "Người gửi chỉ được là USER hoặc AI")
        private String nguoiGui;

        @Schema(description = "Nội dung tin nhắn (tối đa 500 ký tự)")
        @NotBlank(message = "Nội dung lịch sử không được để trống")
        @Size(max = 500, message = "Mỗi tin nhắn lịch sử tối đa 500 ký tự")
        private String noiDung;
    }
}
