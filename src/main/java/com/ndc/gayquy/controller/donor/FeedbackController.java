package com.ndc.gayquy.controller.donor;

import com.ndc.gayquy.common.response.ApiResponse;
import com.ndc.gayquy.dto.donor.FeedbackRequest;
import com.ndc.gayquy.dto.donor.FeedbackResponse;
import com.ndc.gayquy.security.SecurityUtils;
import com.ndc.gayquy.service.donor.FeedbackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/donor/feedbacks")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('NHATAITRO', 'ADMIN')")
@Tag(name = "Donor", description = "Các API dành cho Nhà hảo tâm (Hồ sơ, Đóng góp tài trợ, Đề xuất, Tiến độ & Minh chứng, Lịch sử, Phản hồi)")
public class FeedbackController {

    private final FeedbackService feedbackService;

    @Operation(summary = "Gửi phản hồi / thắc mắc / ý kiến đóng góp",
            description = "Gửi phản hồi có thể gắn với bài gây quỹ hoặc đợt phân bổ cụ thể.")
    @PostMapping
    public ApiResponse<FeedbackResponse> sendFeedback(@Valid @RequestBody FeedbackRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        FeedbackResponse response = feedbackService.sendFeedback(currentUserId, request);
        return ApiResponse.success("Gửi phản hồi thành công", response);
    }

    @Operation(summary = "Xem danh sách phản hồi của tôi kèm câu trả lời",
            description = "Lấy toàn bộ danh sách phản hồi mà tài khoản Nhà hảo tâm đã gửi, kèm nội dung trả lời từ cán bộ quản lý.")
    @GetMapping
    public ApiResponse<List<FeedbackResponse>> getMyFeedbacks() {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        List<FeedbackResponse> response = feedbackService.getMyFeedbacks(currentUserId);
        return ApiResponse.success(response);
    }
}
