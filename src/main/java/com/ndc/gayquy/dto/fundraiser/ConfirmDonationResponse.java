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
@Schema(description = "Kết quả xác nhận đóng góp tài trợ")
public class ConfirmDonationResponse {

    @Schema(description = "Mã đóng góp tài trợ")
    private Long maTaiTro;

    @Schema(description = "Mã bài tài trợ")
    private Long maBaiTaiTro;

    @Schema(description = "Tiêu đề bài tài trợ")
    private String tieuDeBaiTaiTro;

    @Schema(description = "Số tiền thực nhận (VNĐ)")
    private BigDecimal soTienTt;

    @Schema(description = "Tổng tiền đã nhận mới của bài tài trợ sau khi cộng dồn (VNĐ)")
    private BigDecimal tongTienDaNhanMoi;

    @Schema(description = "Trạng thái mới của đóng góp")
    private TrangThaiTaiTro trangThai;

    @Schema(description = "Mã cán bộ xác nhận")
    private Long maCanBo;

    @Schema(description = "Tên cán bộ xác nhận")
    private String tenCanBo;

    @Schema(description = "Thời gian xác nhận nhận tiền")
    private LocalDateTime ngayNhan;

    @Schema(description = "Ghi chú đối soát")
    private String ghiChu;
}
