package com.ndc.gayquy.controller.ai;

import com.ndc.gayquy.common.enums.TenVaiTro;
import com.ndc.gayquy.common.response.ApiResponse;
import com.ndc.gayquy.dto.ai.AiChatRequest;
import com.ndc.gayquy.dto.ai.AiChatResponse;
import com.ndc.gayquy.security.CustomUserDetails;
import com.ndc.gayquy.security.SecurityUtils;
import com.ndc.gayquy.service.ai.AiOrchestratorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('NHATAITRO', 'PHUHUYNH', 'CANBO')")
@Tag(name = "AI Assistant", description = "API Trợ lý ảo AI dành cho Nhà tài trợ, Phụ huynh và Cán bộ quản lý gây quỹ")
public class AiChatController {

    private final AiOrchestratorService aiOrchestratorService;

    @Operation(summary = "Gửi câu hỏi tới Trợ lý ảo AI (Stateless)",
            description = "Hỗ trợ tra cứu và giải đáp theo phạm vi quyền của NHATAITRO, PHUHUYNH hoặc CANBO. Không lưu lịch sử hội thoại vào Database.")
    @PostMapping("/chat")
    public ApiResponse<AiChatResponse> chat(@Valid @RequestBody AiChatRequest request) {
        CustomUserDetails userDetails = SecurityUtils.getCurrentUserDetails();
        TenVaiTro role = TenVaiTro.valueOf(userDetails.getVaiTro());
        AiChatResponse response = aiOrchestratorService.chat(userDetails.getMaNguoiDung(), role, request);
        return ApiResponse.success(response);
    }
}
