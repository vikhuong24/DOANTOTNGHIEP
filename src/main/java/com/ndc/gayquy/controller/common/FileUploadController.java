package com.ndc.gayquy.controller.common;

import com.ndc.gayquy.common.response.ApiResponse;
import com.ndc.gayquy.service.common.FileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Paths;
import java.util.Map;

@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
@Tag(name = "Files", description = "API tải lên hình ảnh/tài liệu dùng chung (Ảnh bìa chiến dịch, biên lai chuyển khoản, minh chứng)")
public class FileUploadController {

    private final FileStorageService fileStorageService;

    @Operation(summary = "Tải lên tệp hình ảnh/tài liệu",
            description = "Tải ảnh bìa chiến dịch (campaigns) hoặc biên lai chuyển khoản (receipts). Trả url và fileName để gửi trong bước lưu nghiệp vụ. API này không tạo bản ghi minh chứng.")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, String>> uploadFile(
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "folder", defaultValue = "others") String folder
    ) {
        String url = fileStorageService.storeFile(file, folder);
        String fileName = Paths.get(url).getFileName().toString();
        return ApiResponse.success("Tải lên tệp thành công", Map.of(
                "url", url,
                "fileName", fileName
        ));
    }
}
