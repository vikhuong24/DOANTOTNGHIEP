package com.ndc.gayquy.dto.fundraiser;

import com.ndc.gayquy.common.enums.TrangThaiTaiTro;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin lượt đăng ký tài trợ chờ duyệt")
public class PendingDonationResponse {

    @Schema(description = "Mã đóng góp tài trợ")
    private Long maTaiTro;

    @Schema(description = "Mã nhà hảo tâm")
    private Long maNguoiDung;

    @Schema(description = "Họ tên nhà hảo tâm")
    private String tenNguoiDung;

    @Schema(description = "Số điện thoại")
    private String sdtNguoiDung;

    @Schema(description = "Email")
    private String emailNguoiDung;

    @Schema(description = "Mã bài tài trợ")
    private Long maBaiTaiTro;

    @Schema(description = "Tiêu đề bài tài trợ")
    private String tieuDeBaiTaiTro;

    @Schema(description = "Tên hiển thị vinh danh")
    private String tenHienThi;

    @Schema(description = "Số tiền đăng ký đóng góp (VNĐ)")
    private BigDecimal soTienDk;

    @Schema(description = "Số tiền thực tế")
    private BigDecimal soTienTt;

    @Schema(description = "Ảnh biên lai chuyển khoản / ủy nhiệm chi")
    private String anhGiaoDich;

    @Schema(description = "Trạng thái đóng góp")
    private TrangThaiTaiTro trangThai;

    @Schema(description = "Ghi chú của người đóng góp")
    private String ghiChu;

    @Schema(description = "Lý do từ chối hoặc yêu cầu bổ sung minh chứng")
    private String lyDo;

    @Schema(description = "Thời gian đăng ký")
    private LocalDateTime ngayGui;
}
