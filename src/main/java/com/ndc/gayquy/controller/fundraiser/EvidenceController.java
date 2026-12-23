package com.ndc.gayquy.controller.fundraiser;

import com.ndc.gayquy.common.enums.LoaiTaiLieu;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.common.response.ApiResponse;
import com.ndc.gayquy.dto.fundraiser.FundraiserEvidenceResponse;
import com.ndc.gayquy.security.SecurityUtils;
import com.ndc.gayquy.service.fundraiser.EvidenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.TransactionException;

@RestController("fundraiserEvidenceController")
@RequestMapping("/fundraiser/evidences")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('CANBO', 'ADMIN')")
@Tag(name = "Fundraiser", description = "Các API dành cho Cán bộ quản lý gây quỹ (Bài đăng, Duyệt đề xuất & xác nhận tiền, Phân bổ, Minh chứng, Phản hồi)")
public class EvidenceController {

    private final EvidenceService evidenceService;

    public record UploadResult(int index, boolean saved, FundraiserEvidenceResponse evidence, String error) {}

    @Operation(summary = "Tải nhiều ảnh, hóa đơn và chứng từ trong một lần",
            description = """
                Thêm từng tệp vào files (Add item). Tối đa 20 MB/tệp và 25 MB cho cả yêu cầu.
                Đặt loaitailieu theo thứ tự, ví dụ HINHANH,HOADON. Bỏ trống để tự chọn
                HOADON cho PDF và HINHANH cho ảnh. Mỗi tệp được lưu độc lập.
                Kiểm tra saved theo index từ 0, chỉ gửi lại các tệp lỗi.
                """)
    @PostMapping(value = "/uploads", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<List<UploadResult>> uploadMany(
            @RequestPart("files") MultipartFile[] files,
            @RequestParam(value = "mabaitaitro", required = false) Long campaign,
            @RequestParam(value = "madotphanbo", required = false) Long batch,
            @Parameter(description = "HINHANH, HOADON, CHUNGTU hoặc KHAC. Một loại cho tất cả hoặc từng loại cách nhau bằng dấu phẩy.")
            @RequestParam(value = "loaitailieu", required = false) String types,
            @RequestParam(value = "mota", required = false) String description) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (files.length == 0 || (campaign == null && batch == null)) {
            throw new AppException(ErrorCode.INVALID_KEY, "Chọn tệp và mã chiến dịch hoặc đợt phân bổ.");
        }
        String[] labels = types == null || types.isBlank() ? new String[0] : types.split(",", -1);
        if (labels.length > 1 && labels.length != files.length) {
            throw new AppException(ErrorCode.INVALID_KEY, "Số loại tài liệu phải khớp số tệp.");
        }
        for (int i = 0; i < labels.length; i++) {
            try {
                labels[i] = LoaiTaiLieu.valueOf(labels[i].trim().toUpperCase(java.util.Locale.ROOT)).name();
            } catch (IllegalArgumentException e) {
                throw new AppException(ErrorCode.INVALID_KEY, "Loại tài liệu không hợp lệ ở vị trí " + (i + 1));
            }
        }
        List<UploadResult> results = new java.util.ArrayList<>();
        for (int i = 0; i < files.length; i++) {
            MultipartFile file = files[i];
            String name = org.springframework.util.StringUtils.getFilename(file.getOriginalFilename());
            String type = labels.length == 0
                    ? ("pdf".equalsIgnoreCase(org.springframework.util.StringUtils.getFilenameExtension(name)) ? "HOADON" : "HINHANH")
                    : labels[labels.length == 1 ? 0 : i];
            try {
                var evidence = evidenceService.uploadEvidence(userId, file, campaign, batch, type,
                        description == null || description.isBlank() ? name : description);
                results.add(new UploadResult(i, true, evidence, null));
            } catch (DataAccessException | TransactionException e) {
                results.add(new UploadResult(i, false, null, "Lỗi lưu dữ liệu. Kiểm tra danh sách minh chứng trước khi thử lại."));
            } catch (AppException e) {
                results.add(new UploadResult(i, false, null, e.getErrorCode() == ErrorCode.INVALID_KEY
                        ? "Kiểm tra định dạng và nội dung tệp." : e.getErrorCode().getMessage()));
            }
        }
        return ApiResponse.success("Đã xử lý yêu cầu tải minh chứng. Xem kết quả từng tệp.", results);
    }

    @Operation(summary = "Tải một minh chứng",
            description = "Tải lên tệp tài liệu thực tế (hình ảnh trao quà, biên bản ký nhận, hóa đơn...), lưu file vật lý vào thư mục uploads/ và lưu bản ghi vào bảng MINHCHUNG.")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<FundraiserEvidenceResponse> uploadEvidence(
            @Parameter(description = "Tệp minh chứng đính kèm (hình ảnh, hóa đơn, chứng từ...)", required = true)
            @RequestPart(value = "file") MultipartFile file,

            @Parameter(description = "Mã bài đăng gây quỹ liên quan (nếu có)")
            @RequestParam(value = "mabaitaitro", required = false) Long mabaitaitro,

            @Parameter(description = "Mã đợt phân bổ liên quan (nếu có)")
            @RequestParam(value = "madotphanbo", required = false) Long madotphanbo,

            @Parameter(description = "Loại minh chứng (HoaDon, HinhAnh, BienBan, PhieuThu, Khac...)")
            @RequestParam(value = "loaitailieu", required = false) String loaitailieu,

            @Parameter(description = "Mô tả nội dung tài liệu minh chứng")
            @RequestParam(value = "mota", required = false) String mota
    ) {
        Long canBoId = SecurityUtils.getCurrentUserId();
        FundraiserEvidenceResponse response = evidenceService.uploadEvidence(
                canBoId, file, mabaitaitro, madotphanbo, loaitailieu, mota
        );
        return ApiResponse.success("Upload và lưu minh chứng thành công", response);
    }

    @Operation(summary = "Cập nhật tệp minh chứng theo mã minh chứng",
            description = "Cập nhật lại đường dẫn tệp (bằng cách upload file mới hoặc truyền duongdantext) và thông tin mô tả cho bản ghi MINHCHUNG đã có.")
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<FundraiserEvidenceResponse> updateEvidence(
            @PathVariable Long id,
            @RequestPart(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "duongdantext", required = false) String duongdantext,
            @RequestParam(value = "mabaitaitro", required = false) Long mabaitaitro,
            @RequestParam(value = "madotphanbo", required = false) Long madotphanbo,
            @RequestParam(value = "loaitailieu", required = false) String loaitailieu,
            @RequestParam(value = "mota", required = false) String mota
    ) {
        Long canBoId = SecurityUtils.getCurrentUserId();
        FundraiserEvidenceResponse response = evidenceService.updateEvidence(
                id, canBoId, file, duongdantext, mabaitaitro, madotphanbo, loaitailieu, mota
        );
        return ApiResponse.success("Cập nhật minh chứng thành công", response);
    }

    @Operation(summary = "Xem danh sách tài liệu minh chứng",
            description = "Tra cứu các tài liệu minh chứng theo bài tài trợ hoặc đợt phân bổ.")
    @GetMapping
    public ApiResponse<List<FundraiserEvidenceResponse>> getEvidences(
            @Parameter(description = "Lọc theo mã bài tài trợ")
            @RequestParam(value = "mabaitaitro", required = false) Long mabaitaitro,

            @Parameter(description = "Lọc theo mã đợt phân bổ")
            @RequestParam(value = "madotphanbo", required = false) Long madotphanbo
    ) {
        List<FundraiserEvidenceResponse> response = evidenceService.getEvidences(mabaitaitro, madotphanbo);
        return ApiResponse.success(response);
    }
}
