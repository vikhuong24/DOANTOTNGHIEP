package com.ndc.gayquy.service.common;

import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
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
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp", "image/gif", "application/pdf"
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

        String contentType = file.getContentType();
        if (contentType != null && !contentType.isBlank()) {
            String normalizedType = contentType.split(";")[0].trim().toLowerCase();
            if (!ALLOWED_CONTENT_TYPES.contains(normalizedType)) {
                throw new AppException(ErrorCode.INVALID_KEY,
                        "Loại MIME của tệp không hợp lệ: " + normalizedType);
            }
        }

        validateMagicBytes(file, ext);

        String uniqueFileName = UUID.randomUUID().toString() + "_" + baseName;
        try {
            Path targetDir = Paths.get(UPLOAD_ROOT, safeFolder).toAbsolutePath().normalize();
            if (!Files.exists(targetDir)) {
                Files.createDirectories(targetDir);
            }
            Path destination = targetDir.resolve(uniqueFileName);
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, destination);
            }
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status != STATUS_ROLLED_BACK) return;
                        try {
                            Files.deleteIfExists(destination);
                        } catch (IOException failure) {
                            log.warn("Không thể dọn tệp mới sau khi giao dịch bị hủy");
                        }
                    }
                });
            }

            String relativeUrl = "/" + UPLOAD_ROOT + "/" + safeFolder + "/" + uniqueFileName;
            return relativeUrl;
        } catch (IOException e) {
            log.error("Lỗi khi lưu tệp upload: {}", e.getMessage(), e);
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, "Không thể lưu tệp tin: " + e.getMessage());
        }
    }

    private void validateMagicBytes(MultipartFile file, String ext) {
        byte[] header = new byte[12];
        int bytesRead;
        try (InputStream is = file.getInputStream()) {
            bytesRead = is.read(header);
        } catch (IOException e) {
            throw new AppException(ErrorCode.INVALID_KEY, "Không thể đọc nội dung tệp tin!");
        }

        if (bytesRead < 4) {
            throw new AppException(ErrorCode.INVALID_KEY, "Tệp tin rỗng hoặc bị hỏng!");
        }

        boolean valid = switch (ext) {
            case "jpg", "jpeg" -> (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF;
            case "png" -> (header[0] & 0xFF) == 0x89 && header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47;
            case "gif" -> header[0] == 0x47 && header[1] == 0x49 && header[2] == 0x46 && header[3] == 0x38;
            case "pdf" -> header[0] == 0x25 && header[1] == 0x50 && header[2] == 0x44 && header[3] == 0x46;
            case "webp" -> bytesRead >= 12
                    && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                    && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
            default -> false;
        };

        if (!valid) {
            throw new AppException(ErrorCode.INVALID_KEY,
                    "Nội dung thực tế của tệp không khớp với định dạng ." + ext + "!");
        }
    }
}
