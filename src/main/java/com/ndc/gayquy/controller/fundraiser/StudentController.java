package com.ndc.gayquy.controller.fundraiser;

import com.ndc.gayquy.common.response.ApiResponse;
import com.ndc.gayquy.dto.fundraiser.CreateOrUpdateStudentRequest;
import com.ndc.gayquy.dto.fundraiser.FundraiserStudentResponse;
import com.ndc.gayquy.dto.fundraiser.ImportStudentRowRequest;
import com.ndc.gayquy.service.fundraiser.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Validated
@RestController("fundraiserStudentController")
@RequestMapping("/fundraiser/students")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('CANBO', 'ADMIN')")
@Tag(name = "Fundraiser", description = "Các API dành cho Cán bộ quản lý gây quỹ (Bài đăng, Duyệt đề xuất & xác nhận tiền, Phân bổ, Minh chứng, Phản hồi, Học sinh)")
public class StudentController {

    private final StudentService studentService;

    @Operation(summary = "Lấy danh sách học sinh (để lập kế hoạch phân bổ học bổng/đồ dùng)",
            description = "Trả về danh sách học sinh chuyên biệt có hỗ trợ tìm kiếm theo từ khóa (họ tên, lớp, loại khuyết tật/hỗ trợ) và lọc theo lớp.")
    @GetMapping
    public ApiResponse<List<FundraiserStudentResponse>> getAllStudents(
            @Parameter(description = "Từ khóa tìm kiếm (họ tên, lớp, loại hỗ trợ)")
            @RequestParam(value = "keyword", required = false) String keyword,
            @Parameter(description = "Lọc theo tên lớp")
            @RequestParam(value = "lop", required = false) String lop
    ) {
        List<FundraiserStudentResponse> response = studentService.getAllStudents(keyword, lop);
        return ApiResponse.success(response);
    }

    @Operation(summary = "Xem chi tiết hồ sơ học sinh",
            description = "Tra cứu thông tin chi tiết một học sinh theo ID kèm thông tin liên hệ phụ huynh.")
    @GetMapping("/{id}")
    public ApiResponse<FundraiserStudentResponse> getStudentById(
            @Parameter(description = "Mã học sinh")
            @PathVariable("id") Long id
    ) {
        FundraiserStudentResponse response = studentService.getStudentById(id);
        return ApiResponse.success(response);
    }

    @Operation(summary = "Thêm mới hồ sơ học sinh")
    @PostMapping
    public ApiResponse<FundraiserStudentResponse> createStudent(@Valid @RequestBody CreateOrUpdateStudentRequest request) {
        FundraiserStudentResponse response = studentService.createStudent(request);
        return ApiResponse.success("Thêm học sinh thành công", response);
    }

    @Operation(summary = "Cập nhật hồ sơ học sinh")
    @PutMapping("/{id}")
    public ApiResponse<FundraiserStudentResponse> updateStudent(
            @PathVariable("id") Long id,
            @Valid @RequestBody CreateOrUpdateStudentRequest request
    ) {
        FundraiserStudentResponse response = studentService.updateStudent(id, request);
        return ApiResponse.success("Cập nhật học sinh thành công", response);
    }

    @Operation(summary = "Xóa hồ sơ học sinh")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteStudent(@PathVariable("id") Long id) {
        studentService.deleteStudent(id);
        return ApiResponse.success("Xóa học sinh thành công", null);
    }

    @Operation(summary = "Nhập danh sách học sinh từ Excel",
            description = "Thêm mới hoặc cập nhật hàng loạt học sinh từ danh sách JSON đã đọc từ Excel.")
    @PostMapping("/import")
    public ApiResponse<Map<String, Integer>> importStudents(@Valid @RequestBody List<ImportStudentRowRequest> rows) {
        Map<String, Integer> result = studentService.importStudents(rows);
        return ApiResponse.success("Nhập danh sách học sinh thành công", result);
    }
}
