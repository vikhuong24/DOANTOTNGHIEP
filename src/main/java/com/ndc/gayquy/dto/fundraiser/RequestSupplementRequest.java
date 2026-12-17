package com.ndc.gayquy.dto.fundraiser;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu Nhà hảo tâm bổ sung hoặc điều chỉnh minh chứng thanh toán")
public class RequestSupplementRequest {

    @Schema(description = "Lý do yêu cầu bổ sung hoặc điều chỉnh minh chứng")
    @NotBlank(message = "Vui lòng nhập lý do yêu cầu bổ sung/điều chỉnh minh chứng")
    @Size(max = 1000, message = "Lý do tối đa 1,000 ký tự")
    @JsonAlias({"lyDo", "lyDoXuLy", "ghiChu"})
    private String lydo;
}
