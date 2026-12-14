package com.ndc.gayquy.dto.admin;

import com.ndc.gayquy.common.enums.TenVaiTro;
import com.ndc.gayquy.common.enums.TrangThaiNguoiDung;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin chi tiết người dùng dành cho Quản trị viên")
public class UserResponse {

    @Schema(description = "Mã người dùng")
    private Long maNguoiDung;

    @Schema(description = "Tên đăng nhập")
    private String tenDangNhap;

    @Schema(description = "Họ và tên")
    private String hoTen;

    @Schema(description = "Số điện thoại")
    private String sdt;

    @Schema(description = "Email")
    private String email;

    @Schema(description = "Địa chỉ liên hệ")
    private String diaChi;

    @Schema(description = "Trạng thái tài khoản")
    private TrangThaiNguoiDung trangThai;

    @Schema(description = "Mã vai trò")
    private Long maVaiTro;

    @Schema(description = "Tên vai trò")
    private TenVaiTro tenVaiTro;

    @Schema(description = "Mô tả vai trò")
    private String moTaVaiTro;

    @Schema(description = "Ngày tạo tài khoản")
    private LocalDateTime ngayTao;

    @Schema(description = "Ngày cập nhật gần nhất")
    private LocalDateTime ngayCapNhat;
}
