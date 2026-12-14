package com.ndc.gayquy.controller.admin;

import com.ndc.gayquy.common.response.ApiResponse;
import com.ndc.gayquy.dto.guest.PageCustomResponse;
import com.ndc.gayquy.dto.admin.CreateUserRequest;
import com.ndc.gayquy.dto.admin.UpdateUserRequest;
import com.ndc.gayquy.dto.admin.UserResponse;
import com.ndc.gayquy.service.admin.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Các API dành cho Quản trị viên hệ thống")
public class UserController {

    private final UserService userService;

    @Operation(summary = "Lấy danh sách người dùng (Tìm kiếm, Lọc theo vai trò, Phân trang)",
            description = "Tìm kiếm theo từ khóa (họ tên, username, email, sđt) và lọc theo mã vai trò (maVaiTro). Nếu truyền page và size thì trả về dữ liệu phân trang.")
    @GetMapping
    public ApiResponse<?> getUsers(
            @Parameter(description = "Từ khóa tìm kiếm (họ tên, username, email, sđt)")
            @RequestParam(value = "keyword", required = false) String keyword,
            @Parameter(description = "Lọc theo mã vai trò (1: ADMIN, 2: HIEUTRUONG, 3: CANBO, 4: NHATAITRO, 5: PHUHUYNH)")
            @RequestParam(value = "roleId", required = false) Long roleId,
            @Parameter(description = "Số trang (bắt đầu từ 0)")
            @RequestParam(value = "page", required = false) Integer page,
            @Parameter(description = "Số lượng bản ghi mỗi trang")
            @RequestParam(value = "size", required = false) Integer size
    ) {
        if (page != null && size != null) {
            Pageable pageable = PageRequest.of(page, size);
            PageCustomResponse<UserResponse> pagedResponse = userService.getUsersPaged(keyword, roleId, pageable);
            return ApiResponse.success(pagedResponse);
        }
        List<UserResponse> list = userService.getUsers(keyword, roleId);
        return ApiResponse.success(list);
    }

    @Operation(summary = "Xem chi tiết người dùng",
            description = "Tra cứu thông tin chi tiết một người dùng theo mã định danh (ID).")
    @GetMapping("/{id}")
    public ApiResponse<UserResponse> getUserById(
            @Parameter(description = "Mã người dùng")
            @PathVariable("id") Long id
    ) {
        UserResponse response = userService.getUserById(id);
        return ApiResponse.success(response);
    }

    @Operation(summary = "Thêm người dùng mới",
            description = "Admin tạo tài khoản mới cho cán bộ, hiệu trưởng, phụ huynh hoặc nhà tài trợ.")
    @PostMapping
    public ApiResponse<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        UserResponse response = userService.createUser(request);
        return ApiResponse.success("Tạo tài khoản người dùng mới thành công", response);
    }

    @Operation(summary = "Cập nhật người dùng (Gộp thông tin, vai trò, trạng thái, mật khẩu)",
            description = "API duy nhất cập nhật người dùng: Cho phép cập nhật họ tên, số điện thoại, email, địa chỉ, mã vai trò, trạng thái (HOATDONG/KHOA), mật khẩu. Trường nào truyền khác null sẽ được cập nhật, trường null giữ nguyên giá trị cũ.")
    @PutMapping("/{id}")
    public ApiResponse<UserResponse> updateUser(
            @Parameter(description = "Mã người dùng")
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        UserResponse response = userService.updateUser(id, request);
        return ApiResponse.success("Cập nhật thông tin người dùng thành công", response);
    }
}
