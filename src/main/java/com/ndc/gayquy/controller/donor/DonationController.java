package com.ndc.gayquy.controller.donor;

import com.ndc.gayquy.common.enums.TrangThaiTaiTro;
import com.ndc.gayquy.common.response.ApiResponse;
import com.ndc.gayquy.dto.donor.*;
import com.ndc.gayquy.security.SecurityUtils;
import com.ndc.gayquy.service.donor.DonationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/donor")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('NHATAITRO', 'ADMIN')")
@Tag(name = "Donor", description = "Các API dành cho Nhà hảo tâm (Hồ sơ, Đóng góp tài trợ, Đề xuất, Tiến độ & Minh chứng, Lịch sử, Phản hồi)")
public class DonationController {

    private final DonationService donationService;

    @Operation(summary = "Đăng ký ủng hộ cho một bài gây quỹ (Tạo bản ghi TAITRO)",
            description = "Tạo yêu cầu đăng ký tài trợ với trạng thái mặc định là 'CHODUYET', không yêu cầu ảnh minh chứng ở bước đăng ký.")
    @PostMapping("/donations/register")
    public ApiResponse<Map<String, Object>> registerDonation(@Valid @RequestBody DonationRegisterRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Long maTaiTro = donationService.registerDonation(currentUserId, request);
        return ApiResponse.success("Đăng ký tài trợ thành công, vui lòng chờ cán bộ nhà trường xét duyệt",
                Map.of("maTaiTro", maTaiTro, "trangThai", "CHODUYET"));
    }

    @Operation(summary = "Tạo đề xuất tài trợ mới (Tạo bản ghi DEXUATTAITRO)",
            description = "Nhà hảo tâm chủ động đề xuất tài trợ một hạng mục mới hoặc gắn vào bài đăng cụ thể.")
    @PostMapping("/donations/propose")
    public ApiResponse<Map<String, Object>> proposeDonation(@Valid @RequestBody DonationProposeRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Long maDeXuat = donationService.proposeDonation(currentUserId, request);
        return ApiResponse.success("Gửi đề xuất tài trợ thành công, nhà trường sẽ xem xét và phản hồi sớm",
                Map.of("maDeXuat", maDeXuat, "trangThai", "CHODUYET"));
    }

    @Operation(summary = "Theo dõi tiến độ các bài đăng đã ủng hộ kèm minh chứng",
            description = "Lấy danh sách các bài đăng gây quỹ mà tài khoản này đã từng ủng hộ, kèm tiến độ % và minh chứng giải ngân.")
    @GetMapping("/campaigns/progress")
    public ApiResponse<List<CampaignProgressResponse>> getCampaignsProgress() {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        List<CampaignProgressResponse> response = donationService.getCampaignsProgress(currentUserId);
        return ApiResponse.success(response);
    }

    @Operation(summary = "Xem toàn bộ lịch sử đóng góp của Nhà hảo tâm",
            description = "Xem tổng số tiền đã đóng góp thành công, chi tiết từng khoản ủng hộ trực tiếp và các đề xuất tài trợ.")
    @GetMapping("/donations/history")
    public ApiResponse<DonationHistoryResponse> getDonationHistory() {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        DonationHistoryResponse response = donationService.getDonationHistory(currentUserId);
        return ApiResponse.success(response);
    }

    @Operation(summary = "Lấy danh sách tài trợ đã được duyệt của Nhà hảo tâm",
            description = "Trả về các đăng ký tài trợ đã được phê duyệt (DADUYET, CANBOSUNG, CHOXACNHAN, DANHAN) kèm thông tin tài khoản thanh toán.")
    @GetMapping("/donations/approved")
    public ApiResponse<List<DonorDonationDetailResponse>> getApprovedDonations(
            @RequestParam(value = "trangThai", required = false) TrangThaiTaiTro trangThai
    ) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(donationService.getApprovedDonations(currentUserId, trangThai));
    }

    @Operation(summary = "Xem chi tiết một đăng ký tài trợ của Nhà hảo tâm",
            description = "Hiển thị thông tin đăng ký, trạng thái, lý do xử lý và thông tin tài khoản ngân hàng của nhà trường (nếu đã được duyệt).")
    @GetMapping("/donations/{id}")
    public ApiResponse<DonorDonationDetailResponse> getDonationDetail(@PathVariable("id") Long id) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(donationService.getDonationDetail(currentUserId, id));
    }

    @Operation(summary = "Tải lên ảnh minh chứng thanh toán sau khi đăng ký được duyệt",
            description = "Chỉ cho phép khi đăng ký ở trạng thái DADUYET hoặc CANBOSUNG. Sau khi gửi, trạng thái chuyển thành CHOXACNHAN.")
    @PutMapping("/donations/{id}/proof")
    public ApiResponse<DonorDonationDetailResponse> submitPaymentProof(
            @PathVariable("id") Long id,
            @Valid @RequestBody SubmitPaymentProofRequest request
    ) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        DonorDonationDetailResponse response = donationService.submitPaymentProof(currentUserId, id, request);
        return ApiResponse.success("Đã gửi minh chứng thanh toán, vui lòng chờ cán bộ đối soát xác nhận", response);
    }
}
