package com.ndc.gayquy.dto.donor;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu tải lên ảnh minh chứng thanh toán sau khi đăng ký được duyệt")
public class SubmitPaymentProofRequest {

    @Schema(description = "Đường dẫn ảnh biên lai / xác nhận giao dịch chuyển khoản")
    @NotBlank(message = "Vui lòng tải lên ảnh minh chứng giao dịch chuyển khoản")
    @Size(max = 255, message = "Đường dẫn ảnh tối đa 255 ký tự")
    private String anhGiaoDich;

    @Schema(description = "Ghi chú thêm về giao dịch chuyển khoản")
    @Size(max = 1000, message = "Ghi chú tối đa 1,000 ký tự")
    private String ghiChu;
}
