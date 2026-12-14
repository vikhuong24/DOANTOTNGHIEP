package com.ndc.gayquy.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu tạo người dùng mới từ Quản trị viên")
public class CreateUserRequest {

    @Schema(description = "Tên đăng nhập")
    @NotBlank(message = "Tên đăng nhập không được để trống")
    @Size(min = 3, max = 50, message = "Tên đăng nhập phải từ 3 đến 50 ký tự")
    private String tenDangNhap;

    @Schema(description = "Mật khẩu")
    @NotBlank(message = "Mật khẩu không được để trống")
    @Size(min = 6, message = "Mật khẩu phải từ 6 ký tự trở lên")
    private String matKhau;

    @Schema(description = "Họ và tên người dùng")
    @NotBlank(message = "Họ và tên không được để trống")
    @Size(max = 100, message = "Họ và tên tối đa 100 ký tự")
    private String hoTen;

    @Schema(description = "Số điện thoại")
    @Size(max = 15, message = "Số điện thoại tối đa 15 ký tự")
    private String sdt;

    @Schema(description = "Email")
    @Email(message = "Email không đúng định dạng")
    @Size(max = 100, message = "Email tối đa 100 ký tự")
    private String email;

    @Schema(description = "Địa chỉ")
    private String diaChi;

    @Schema(description = "Mã vai trò (1: ADMIN, 2: HIEUTRUONG, 3: CANBO, 4: NHATAITRO, 5: PHUHUYNH)")
    @NotNull(message = "Mã vai trò không được để trống")
    private Long maVaiTro;

    @Schema(description = "Trạng thái tài khoản (HOATDONG, KHOA)")
    private String trangThai;
}
