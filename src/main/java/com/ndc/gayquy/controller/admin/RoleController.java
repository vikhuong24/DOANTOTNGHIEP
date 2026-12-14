package com.ndc.gayquy.controller.admin;

import com.ndc.gayquy.common.response.ApiResponse;
import com.ndc.gayquy.dto.admin.RoleResponse;
import com.ndc.gayquy.service.admin.RoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/roles")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Các API dành cho Quản trị viên hệ thống")
public class RoleController {

    private final RoleService roleService;

    @Operation(summary = "Lấy danh sách các vai trò trong hệ thống",
            description = "Trả về danh mục toàn bộ vai trò hiện có (ADMIN, HIEUTRUONG, CANBO, NHATAITRO, PHUHUYNH).")
    @GetMapping
    public ApiResponse<List<RoleResponse>> getAllRoles() {
        List<RoleResponse> response = roleService.getAllRoles();
        return ApiResponse.success(response);
    }
}
