package com.ndc.gayquy.dto.fundraiser;

import com.ndc.gayquy.common.enums.TrangThaiDeXuat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin đề xuất tài trợ chờ duyệt")
public class PendingProposalResponse {

    @Schema(description = "Mã đề xuất")
    private Long maDeXuat;

    @Schema(description = "Mã người gửi đề xuất")
    private Long maNguoiDung;

    @Schema(description = "Họ tên người gửi đề xuất")
    private String tenNguoiDung;

    @Schema(description = "Số điện thoại người gửi")
    private String sdtNguoiDung;

    @Schema(description = "Email người gửi")
    private String emailNguoiDung;

    @Schema(description = "Mã bài tài trợ liên quan")
    private Long maBaiTaiTro;

    @Schema(description = "Tiêu đề bài tài trợ")
    private String tieuDeBaiTaiTro;

    @Schema(description = "Tiêu đề đề xuất")
    private String tieuDe;

    @Schema(description = "Số tiền đề xuất (VNĐ)")
    private BigDecimal soTienDx;

    @Schema(description = "Mục đích sử dụng kinh phí")
    private String mucDichSd;

    @Schema(description = "Trạng thái đề xuất")
    private TrangThaiDeXuat trangThai;

    @Schema(description = "Thời gian gửi đề xuất")
    private LocalDateTime ngayGui;

    @Schema(description = "Thời gian xử lý")
    private LocalDateTime ngayXuLy;

    @Schema(description = "Lý do từ chối (nếu có)")
    private String lyDoTuChoi;
}
