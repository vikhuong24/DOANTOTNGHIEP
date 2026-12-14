package com.ndc.gayquy.dto.parent;

import com.ndc.gayquy.common.enums.TrangThaiDotPhanBo;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Lịch sử nhận hỗ trợ của học sinh")
public class StudentSupportHistoryResponse {

    @Schema(description = "Mã chi tiết phân bổ")
    private Long maChiTietPhanBo;

    @Schema(description = "Mã đợt phân bổ")
    private Long maDotPhanBo;

    @Schema(description = "Tên đợt phân bổ")
    private String tenDotPhanBo;

    @Schema(description = "Mã bài tài trợ liên quan")
    private Long maBaiTaiTro;

    @Schema(description = "Tiêu đề bài tài trợ liên quan")
    private String tieuDeBaiTaiTro;

    @Schema(description = "Số tiền học sinh nhận được")
    private BigDecimal soTien;

    @Schema(description = "Họ tên người đại diện nhận thay")
    private String nguoiNhan;

    @Schema(description = "Thời gian nhận tiền / quà")
    private LocalDateTime ngayNhan;

    @Schema(description = "Ghi chú phân bổ")
    private String ghiChu;

    @Schema(description = "Trạng thái đợt phân bổ")
    private TrangThaiDotPhanBo trangThaiDotPhanBo;

    @Schema(description = "Ngày tổ chức trao")
    private LocalDateTime ngayTrao;
}
