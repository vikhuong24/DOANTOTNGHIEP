package com.ndc.gayquy.service.common;

import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class FileStorageService {

    private static final String UPLOAD_ROOT = "uploads";
    private static final Set<String> ALLOWED_FOLDERS = Set.of(
            "campaigns", "banners", "receipts", "evidences", "proofs", "others"
    );
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "webp", "gif", "pdf"
    );

    /**
     * Lưu file upload vào thư mục uploads/<folder>/ và trả về đường dẫn tương đối /uploads/<folder>/<filename>.
     */
    public String storeFile(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.INVALID_KEY, "Vui lòng chọn tệp tin đính kèm!");
        }

        String safeFolder = (folder != null && ALLOWED_FOLDERS.contains(folder.trim().toLowerCase()))
                ? folder.trim().toLowerCase()
                : "others";

        String originalFileName = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "file.jpg"
        );
        String baseName = Paths.get(originalFileName).getFileName().toString()
                .replaceAll("[^a-zA-Z0-9._-]", "_");

        String ext = "";
        int dotIndex = baseName.lastIndexOf('.');
        if (dotIndex >= 0 && dotIndex < baseName.length() - 1) {
            ext = baseName.substring(dotIndex + 1).toLowerCase();
        }
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new AppException(ErrorCode.INVALID_KEY,
                    "Định dạng tệp không được hỗ trợ! Chỉ chấp nhận: jpg, jpeg, png, webp, gif, pdf.");
        }

        String uniqueFileName = UUID.randomUUID().toString().substring(0, 8) + "_" + baseName;
        try {
            Path targetDir = Paths.get(UPLOAD_ROOT, safeFolder).toAbsolutePath().normalize();
            if (!Files.exists(targetDir)) {
                Files.createDirectories(targetDir);
            }
            Path destination = targetDir.resolve(uniqueFileName);
            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);

            String relativeUrl = "/" + UPLOAD_ROOT + "/" + safeFolder + "/" + uniqueFileName;
            log.info("Đã lưu tệp upload tại: {} (URL: {})", destination, relativeUrl);
            return relativeUrl;
        } catch (IOException e) {
            log.error("Lỗi khi lưu tệp upload: {}", e.getMessage(), e);
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, "Không thể lưu tệp tin: " + e.getMessage());
        }
    }
}
