package com.ndc.gayquy.service.fundraiser;

import com.ndc.gayquy.common.enums.LoaiTaiLieu;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.fundraiser.FundraiserEvidenceResponse;
import com.ndc.gayquy.entity.DotPhanBo;
import com.ndc.gayquy.entity.MinhChung;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.entity.TTTaiTro;
import com.ndc.gayquy.repository.DotPhanBoRepository;
import com.ndc.gayquy.repository.MinhChungRepository;
import com.ndc.gayquy.repository.NguoiDungRepository;
import com.ndc.gayquy.repository.TTTaiTroRepository;
import com.ndc.gayquy.security.SecurityUtils;
import com.ndc.gayquy.service.common.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service("fundraiserEvidenceService")
@RequiredArgsConstructor
public class EvidenceService {

    private final MinhChungRepository minhChungRepository;
    private final TTTaiTroRepository ttTaiTroRepository;
    private final DotPhanBoRepository dotPhanBoRepository;
    private final NguoiDungRepository nguoiDungRepository;
    private final FileStorageService fileStorageService;

    /**
     * Upload file minh chứng thực tế bằng MultipartFile và lưu bản ghi vào MINHCHUNG.
     */
    @Transactional
    public FundraiserEvidenceResponse uploadEvidence(
            Long canBoId,
            MultipartFile file,
            Long maBaiTaiTro,
            Long maDotPhanBo,
            String loaiTaiLieuStr,
            String moTa
    ) {
        NguoiDung canBo = nguoiDungRepository.findById(canBoId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        // 1. Lưu file vật lý vào thư mục uploads/evidences/ qua FileStorageService
        String duongDanTep = fileStorageService.storeFile(file, "evidences");
        log.info("Cán bộ #{} đã tải lên file minh chứng: {}", canBoId, duongDanTep);

        // 2. Tra cứu bài tài trợ / đợt phân bổ liên quan
        TTTaiTro baiTaiTro = null;
        if (maBaiTaiTro != null) {
            baiTaiTro = ttTaiTroRepository.findById(maBaiTaiTro)
                    .orElseThrow(() -> new AppException(ErrorCode.BAI_TAI_TRO_NOT_FOUND));
        }

        DotPhanBo dotPhanBo = null;
        if (maDotPhanBo != null) {
            dotPhanBo = dotPhanBoRepository.findById(maDotPhanBo)
                    .orElseThrow(() -> new AppException(ErrorCode.DOT_PHAN_BO_NOT_FOUND));
            if (baiTaiTro == null && dotPhanBo.getBaiTaiTro() != null) {
                baiTaiTro = dotPhanBo.getBaiTaiTro();
            }
        }

        // 3. Chuẩn hóa loại tài liệu minh chứng
        LoaiTaiLieu loai = LoaiTaiLieu.from(loaiTaiLieuStr);

        // 4. Tạo đối tượng MINHCHUNG lưu vào Database
        MinhChung minhChung = MinhChung.builder()
                .baiTaiTro(baiTaiTro)
                .dotPhanBo(dotPhanBo)
                .loaiTaiLieu(loai)
                .duongDanTep(duongDanTep)
                .moTa(moTa != null ? moTa.trim() : null)
                .ngayTaiLen(LocalDateTime.now())
                .nguoiDung(canBo)
                .build();

        MinhChung saved = minhChungRepository.save(minhChung);
        log.info("Đã lưu bản ghi MINHCHUNG #{} thành công với đường dẫn {}", saved.getMaMinhChung(), duongDanTep);

        return mapToEvidenceResponse(saved);
    }

    /**
     * Cập nhật bản ghi MINHCHUNG hiện có (hỗ trợ upload file mới thay thế hoặc cập nhật mô tả/loại tài liệu).
     */
    @Transactional
    public FundraiserEvidenceResponse updateEvidence(
            Long id,
            Long canBoId,
            MultipartFile file,
            String duongDanTepMoi,
            Long maBaiTaiTro,
            Long maDotPhanBo,
            String loaiTaiLieuStr,
            String moTa
    ) {
        MinhChung minhChung = minhChungRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_KEY, "Không tìm thấy minh chứng #" + id));

        validateEvidenceOwnershipOrAdmin(minhChung, canBoId);

        NguoiDung canBo = nguoiDungRepository.findById(canBoId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        if (minhChung.getNguoiDung() == null) {
            minhChung.setNguoiDung(canBo);
        }

        if (file != null && !file.isEmpty()) {
            String storedPath = fileStorageService.storeFile(file, "evidences");
            minhChung.setDuongDanTep(storedPath);
        } else if (duongDanTepMoi != null && !duongDanTepMoi.isBlank()
                && !duongDanTepMoi.trim().equalsIgnoreCase("string")) {
            String trimmedPath = duongDanTepMoi.trim();
            if (!trimmedPath.startsWith("/uploads/")) {
                throw new AppException(ErrorCode.INVALID_KEY, "Đường dẫn tệp minh chứng không hợp lệ!");
            }
            minhChung.setDuongDanTep(trimmedPath);
        }

        if (maBaiTaiTro != null && maBaiTaiTro > 0) {
            TTTaiTro baiTaiTro = ttTaiTroRepository.findById(maBaiTaiTro)
                    .orElseThrow(() -> new AppException(ErrorCode.BAI_TAI_TRO_NOT_FOUND));
            if (!SecurityUtils.isCurrentUserAdmin() && baiTaiTro.getCanBo() != null
                    && !baiTaiTro.getCanBo().getMaNguoiDung().equals(canBoId)) {
                throw new AppException(ErrorCode.UNAUTHORIZED, "Bạn không có quyền gán minh chứng vào bài tài trợ của cán bộ khác!");
            }
            minhChung.setBaiTaiTro(baiTaiTro);
        }

        if (maDotPhanBo != null && maDotPhanBo > 0) {
            DotPhanBo dotPhanBo = dotPhanBoRepository.findById(maDotPhanBo)
                    .orElseThrow(() -> new AppException(ErrorCode.DOT_PHAN_BO_NOT_FOUND));
            if (!SecurityUtils.isCurrentUserAdmin() && dotPhanBo.getCanBo() != null
                    && !dotPhanBo.getCanBo().getMaNguoiDung().equals(canBoId)) {
                throw new AppException(ErrorCode.UNAUTHORIZED, "Bạn không có quyền gán minh chứng vào đợt phân bổ của cán bộ khác!");
            }
            minhChung.setDotPhanBo(dotPhanBo);
        }

        if (loaiTaiLieuStr != null && !loaiTaiLieuStr.isBlank()
                && !loaiTaiLieuStr.trim().equalsIgnoreCase("string")) {
            minhChung.setLoaiTaiLieu(LoaiTaiLieu.from(loaiTaiLieuStr));
        }

        if (moTa != null && !moTa.isBlank()
                && !moTa.trim().equalsIgnoreCase("string")) {
            minhChung.setMoTa(moTa.trim());
        }

        minhChung.setNgayTaiLen(LocalDateTime.now());
        MinhChung updated = minhChungRepository.save(minhChung);
        log.info("Cán bộ #{} đã cập nhật MINHCHUNG #{} -> đường dẫn: {}", canBoId, id, updated.getDuongDanTep());

        return mapToEvidenceResponse(updated);
    }

    /**
     * Lấy danh sách tài liệu minh chứng (hỗ trợ lọc theo bài tài trợ hoặc đợt phân bổ)
     */
    @Transactional(readOnly = true)
    public List<FundraiserEvidenceResponse> getEvidences(Long maBaiTaiTro, Long maDotPhanBo) {
        List<MinhChung> list;
        if (maDotPhanBo != null) {
            list = minhChungRepository.findByDotPhanBo_MaDotPhanBo(maDotPhanBo);
        } else if (maBaiTaiTro != null) {
            list = minhChungRepository.findByBaiTaiTro_MaBaiTaiTro(maBaiTaiTro);
        } else {
            list = minhChungRepository.findAllByOrderByNgayTaiLenDesc();
        }

        return list.stream()
                .map(this::mapToEvidenceResponse)
                .collect(Collectors.toList());
    }

    private void validateEvidenceOwnershipOrAdmin(MinhChung minhChung, Long canBoId) {
        if (SecurityUtils.isCurrentUserAdmin()) {
            return;
        }
        boolean isUploader = minhChung.getNguoiDung() != null
                && minhChung.getNguoiDung().getMaNguoiDung().equals(canBoId);
        boolean isCampaignOwner = minhChung.getBaiTaiTro() != null
                && minhChung.getBaiTaiTro().getCanBo() != null
                && minhChung.getBaiTaiTro().getCanBo().getMaNguoiDung().equals(canBoId);
        boolean isDistributionOwner = minhChung.getDotPhanBo() != null
                && minhChung.getDotPhanBo().getCanBo() != null
                && minhChung.getDotPhanBo().getCanBo().getMaNguoiDung().equals(canBoId);

        if (!isUploader && !isCampaignOwner && !isDistributionOwner) {
            log.warn("Cán bộ #{} cố gắng chỉnh sửa minh chứng #{} không thuộc quyền", canBoId, minhChung.getMaMinhChung());
            throw new AppException(ErrorCode.UNAUTHORIZED,
                    "Bạn chỉ có thể cập nhật minh chứng do chính mình tải lên hoặc thuộc chiến dịch/đợt phân bổ bạn phụ trách!");
        }
    }

    private FundraiserEvidenceResponse mapToEvidenceResponse(MinhChung m) {
        TTTaiTro bai = m.getBaiTaiTro();
        DotPhanBo dot = m.getDotPhanBo();
        if (bai == null && dot != null) {
            bai = dot.getBaiTaiTro();
        }
        NguoiDung u = m.getNguoiDung();

        return FundraiserEvidenceResponse.builder()
                .maMinhChung(m.getMaMinhChung())
                .maBaiTaiTro(bai != null ? bai.getMaBaiTaiTro() : null)
                .tieuDeBaiTaiTro(bai != null ? bai.getTieuDe() : null)
                .maDotPhanBo(dot != null ? dot.getMaDotPhanBo() : null)
                .tenDotPhanBo(dot != null ? dot.getTenDot() : null)
                .loaiTaiLieu(m.getLoaiTaiLieu())
                .duongDanTep(m.getDuongDanTep())
                .moTa(m.getMoTa())
                .ngayTaiLen(m.getNgayTaiLen())
                .maNguoiDung(u != null ? u.getMaNguoiDung() : null)
                .tenNguoiDung(u != null ? u.getHoTen() : null)
                .build();
    }
}
