package com.ndc.gayquy.dto.donor;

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
@Schema(description = "Chi tiết đăng ký tài trợ của Nhà hảo tâm kèm thông tin thanh toán")
public class DonorDonationDetailResponse {
    private Long maTaiTro;
    private Long maBaiTaiTro;
    private String tieuDeBaiTaiTro;
    private String anhBiaBaiTaiTro;
    private BigDecimal mucTieuBaiTaiTro;
    private BigDecimal tongTienDaNhanBaiTaiTro;
    private String tenHienThi;
    private BigDecimal soTienDk;
    private BigDecimal soTienTt;
    private String anhGiaoDich;
    private TrangThaiTaiTro trangThai;
    private String ghiChu;
    private String lyDo;
    private LocalDateTime ngayGui;
    private LocalDateTime ngayNhan;
    private PaymentInfoResponse thongTinThanhToan;
}
