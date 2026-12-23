package com.ndc.gayquy.dto.fundraiser;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu tạo đợt phân bổ và chi tiết phân bổ cho học sinh")
public class CreateDistributionRequest {

    @Schema(description = "Mã bài tài trợ nguồn kinh phí")
    @NotNull(message = "Mã bài tài trợ không được để trống")
    @Positive(message = "Mã bài tài trợ phải là số nguyên dương")
    private Long maBaiTaiTro;

    @Schema(description = "Tên đợt phân bổ")
    @NotBlank(message = "Tên đợt phân bổ không được để trống")
    @Size(min = 5, max = 255, message = "Tên đợt phân bổ phải từ 5 đến 255 ký tự")
    private String tenDot;

    @Schema(description = "Thời gian dự kiến trao")
    private LocalDateTime ngayTrao;

    @Schema(description = "Danh sách chi tiết phân bổ cho các học sinh")
    @Valid
    private List<@jakarta.validation.constraints.NotNull DistributionDetailItemRequest> chiTietPhanBo;

    @jakarta.validation.constraints.DecimalMin("1000")
    @jakarta.validation.constraints.Digits(integer = 13, fraction = 2)
    private java.math.BigDecimal soTienChung;

    @Size(max = 255)
    private String ghiChuChung;

    @AssertTrue(message = "Chọn phân bổ theo học sinh hoặc một khoản dùng chung")
    public boolean isPhamViHopLe() {
        return (soTienChung != null) != (chiTietPhanBo != null && !chiTietPhanBo.isEmpty());
    }
}
