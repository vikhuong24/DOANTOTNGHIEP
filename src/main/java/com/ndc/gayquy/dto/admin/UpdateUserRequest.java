package com.ndc.gayquy.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu cập nhật thông tin người dùng")
public class UpdateUserRequest {

    @Schema(description = "Họ và tên người dùng")
    @Size(max = 100, message = "Họ và tên tối đa 100 ký tự")
    private String hoTen;

    @Schema(description = "Số điện thoại")
    @Size(max = 15, message = "Số điện thoại tối đa 15 ký tự")
    private String sdt;

    @Schema(description = "Email")
    @Email(message = "Email không đúng định dạng")
    @Size(max = 100, message = "Email tối đa 100 ký tự")
    private String email;

    @Schema(description = "Địa chỉ liên hệ")
    private String diaChi;

    @Schema(description = "Mã vai trò mới (1: ADMIN, 2: HIEUTRUONG, 3: CANBO, 4: NHATAITRO, 5: PHUHUYNH)")
    private Long maVaiTro;

    @Schema(description = "Trạng thái tài khoản (HOATDONG hoặc KHOA)")
    private String trangThai;

    @Schema(description = "Mật khẩu mới (bỏ trống nếu không muốn đổi)")
    @Size(min = 6, message = "Mật khẩu mới phải từ 6 ký tự trở lên")
    private String matKhau;
}
