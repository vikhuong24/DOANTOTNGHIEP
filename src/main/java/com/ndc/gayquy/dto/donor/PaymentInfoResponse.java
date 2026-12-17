package com.ndc.gayquy.dto.donor;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin tài khoản ngân hàng tiếp nhận tài trợ của nhà trường")
public class PaymentInfoResponse {
    private String tenNganHang;
    private String soTaiKhoan;
    private String chuTaiKhoan;
    private String noiDungChuyenKhoan;
}
