package com.ndc.gayquy.dto.admin;

import com.ndc.gayquy.common.enums.TenVaiTro;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin vai trò hệ thống")
public class RoleResponse {

    @Schema(description = "Mã vai trò")
    private Long maVaiTro;

    @Schema(description = "Tên vai trò")
    private TenVaiTro tenVaiTro;

    @Schema(description = "Mô tả vai trò")
    private String moTa;
}
