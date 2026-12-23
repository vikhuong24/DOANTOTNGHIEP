package com.ndc.gayquy.dto.fundraiser;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu xác nhận đã nhận tiền đóng góp tài trợ")
public class ConfirmDonationRequest {

    @Schema(description = "Số tiền thực tế nhà trường đã nhận (VNĐ, bắt buộc cán bộ đối soát nhập)")
    @NotNull(message = "Vui lòng nhập số tiền thực tế nhà trường đã nhận")
    @Positive(message = "Số tiền thực nhận phải lớn hơn 0")
    @DecimalMin(value = "1000", message = "Số tiền tối thiểu là 1,000 VNĐ")
    @Digits(integer = 13, fraction = 2, message = "Số tiền không hợp lệ")
    private BigDecimal soTienTt;

    @Schema(description = "Ghi chú đối soát của cán bộ")
    private String ghiChu;
}
