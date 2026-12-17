package com.ndc.gayquy.service.fundraiser;

import com.ndc.gayquy.common.enums.TrangThaiBaiDang;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.fundraiser.CampaignDetailResponse;
import com.ndc.gayquy.dto.fundraiser.CreateCampaignRequest;
import com.ndc.gayquy.dto.fundraiser.UpdateCampaignRequest;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.entity.TTTaiTro;
import com.ndc.gayquy.repository.NguoiDungRepository;
import com.ndc.gayquy.repository.TTTaiTroRepository;
import com.ndc.gayquy.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service("fundraiserCampaignService")
@RequiredArgsConstructor
public class CampaignService {

    private final TTTaiTroRepository ttTaiTroRepository;
    private final NguoiDungRepository nguoiDungRepository;

    /**
     * 1.1 Tạo bài đăng gây quỹ mới
     */
    @Transactional
    public CampaignDetailResponse createCampaign(Long canBoId, CreateCampaignRequest request) {
        NguoiDung canBo = nguoiDungRepository.findById(canBoId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        if (request.getMucTieu() == null || request.getMucTieu().compareTo(BigDecimal.ZERO) <= 0) {
            throw new AppException(ErrorCode.INVALID_AMOUNT, "Số tiền mục tiêu vận động phải lớn hơn 0!");
        }

        if (request.getNgayBatDau() != null && request.getNgayKetThuc() != null && request.getNgayKetThuc().isBefore(request.getNgayBatDau())) {
            throw new AppException(ErrorCode.INVALID_KEY, "Ngày kết thúc không được nhỏ hơn ngày bắt đầu!");
        }

        TrangThaiBaiDang initialStatus = request.getTrangThai() != null
                ? request.getTrangThai()
                : TrangThaiBaiDang.CHODUYET;
        if (initialStatus != TrangThaiBaiDang.NHAP && initialStatus != TrangThaiBaiDang.CHODUYET) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Cán bộ chỉ có thể khởi tạo bài đăng ở trạng thái NHAP hoặc CHODUYET. Việc phê duyệt do Hiệu trưởng thực hiện!");
        }

        TTTaiTro campaign = TTTaiTro.builder()
                .tieuDe(request.getTieuDe().trim())
                .noiDung(request.getNoiDung().trim())
                .anhBia(request.getAnhBia() != null ? request.getAnhBia().trim() : null)
                .mucTieu(request.getMucTieu())
                .tongTienDaNhan(BigDecimal.ZERO)
                .trangThai(initialStatus)
                .canBo(canBo)
                .ngayBatDau(request.getNgayBatDau())
                .ngayKetThuc(request.getNgayKetThuc())
                .build();

        TTTaiTro saved = ttTaiTroRepository.save(campaign);
        log.info("Cán bộ #{} đã tạo bài đăng gây quỹ mới #{}", canBoId, saved.getMaBaiTaiTro());

        return mapToDetailResponse(saved);
    }

    /**
     * 1.2 Chỉnh sửa bài đăng gây quỹ (Partial Update: Lấy từ DB, trường khác null mới ghi đè)
     */
    @Transactional
    public CampaignDetailResponse updateCampaign(Long maBaiTaiTro, Long canBoId, UpdateCampaignRequest request) {
        TTTaiTro campaign = ttTaiTroRepository.findById(maBaiTaiTro)
                .orElseThrow(() -> new AppException(ErrorCode.BAI_TAI_TRO_NOT_FOUND));

        validateCampaignOwnerOrAdmin(campaign, canBoId, "chỉnh sửa");

        // Không cho phép gửi duyệt hoặc chỉnh sửa bài đăng đã kết thúc
        if (campaign.resolveEffectiveTrangThai() == TrangThaiBaiDang.KETTHUC) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION, "Bài đăng đã kết thúc, không được phép chỉnh sửa hoặc gửi duyệt lại!");
        }

        // Validate ngày bắt đầu và kết thúc
        LocalDateTime startDate = request.getNgayBatDau() != null ? request.getNgayBatDau() : campaign.getNgayBatDau();
        LocalDateTime endDate = request.getNgayKetThuc() != null ? request.getNgayKetThuc() : campaign.getNgayKetThuc();
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new AppException(ErrorCode.INVALID_KEY, "Ngày kết thúc không được nhỏ hơn ngày bắt đầu!");
        }

        // Validate số tiền không được âm nếu có cập nhật
        if (request.getMucTieu() != null) {
            if (request.getMucTieu().compareTo(BigDecimal.ZERO) <= 0) {
                throw new AppException(ErrorCode.INVALID_AMOUNT, "Số tiền mục tiêu phải lớn hơn 0!");
            }
            campaign.setMucTieu(request.getMucTieu());
        }

        // Partial update các trường khác
        if (request.getTieuDe() != null && !request.getTieuDe().isBlank()) {
            campaign.setTieuDe(request.getTieuDe().trim());
        }
        if (request.getNoiDung() != null && !request.getNoiDung().isBlank()) {
            campaign.setNoiDung(request.getNoiDung().trim());
        }
        if (request.getAnhBia() != null && !request.getAnhBia().isBlank()) {
            campaign.setAnhBia(request.getAnhBia().trim());
        }
        if (request.getTrangThai() != null && request.getTrangThai() != campaign.getTrangThai()) {
            validateFundraiserStatusTransition(campaign.getTrangThai(), request.getTrangThai());
            campaign.setTrangThai(request.getTrangThai());
        }
        if (request.getNgayBatDau() != null) {
            campaign.setNgayBatDau(request.getNgayBatDau());
        }
        if (request.getNgayKetThuc() != null) {
            campaign.setNgayKetThuc(request.getNgayKetThuc());
        }

        TTTaiTro saved = ttTaiTroRepository.save(campaign);
        log.info("Cán bộ #{} đã cập nhật bài đăng gây quỹ #{}", canBoId, maBaiTaiTro);

        return mapToDetailResponse(saved);
    }

    /**
     * 1.3 Lấy danh sách bài đăng do cán bộ này tạo
     */
    @Transactional(readOnly = true)
    public List<CampaignDetailResponse> getMyCampaigns(Long canBoId) {
        List<TTTaiTro> list = ttTaiTroRepository.findByCanBo_MaNguoiDungOrderByMaBaiTaiTroDesc(canBoId);
        return list.stream()
                .map(this::mapToDetailResponse)
                .collect(Collectors.toList());
    }

    /**
     * 1.4 Lấy chi tiết bài đăng
     */
    @Transactional(readOnly = true)
    public CampaignDetailResponse getCampaignDetail(Long maBaiTaiTro, Long canBoId) {
        TTTaiTro campaign = ttTaiTroRepository.findById(maBaiTaiTro)
                .orElseThrow(() -> new AppException(ErrorCode.BAI_TAI_TRO_NOT_FOUND));

        validateCampaignOwnerOrAdmin(campaign, canBoId, "xem chi tiết");

        return mapToDetailResponse(campaign);
    }

    private void validateCampaignOwnerOrAdmin(TTTaiTro campaign, Long canBoId, String action) {
        boolean isAdmin = SecurityUtils.isCurrentUserAdmin();
        if (!isAdmin && campaign.getCanBo() != null && !campaign.getCanBo().getMaNguoiDung().equals(canBoId)) {
            log.warn("Cán bộ #{} cố gắng {} bài đăng #{} của cán bộ khác", canBoId, action, campaign.getMaBaiTaiTro());
            throw new AppException(ErrorCode.UNAUTHORIZED, "Bạn chỉ có thể " + action + " bài đăng do chính mình tạo!");
        }
    }

    private void validateFundraiserStatusTransition(TrangThaiBaiDang current, TrangThaiBaiDang target) {
        if (target == TrangThaiBaiDang.DADUYET || target == TrangThaiBaiDang.TUCHOI) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Cán bộ không có quyền tự chuyển trạng thái sang " + target.name() + ". Việc phê duyệt/từ chối do Hiệu trưởng thực hiện!");
        }
        if (current == TrangThaiBaiDang.DADUYET && target != TrangThaiBaiDang.KETTHUC) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Bài đăng đã duyệt không thể chuyển ngược về " + target.name() + "!");
        }
        if (current != TrangThaiBaiDang.DADUYET && target == TrangThaiBaiDang.KETTHUC) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Chỉ có thể kết thúc bài đăng đang ở trạng thái DADUYET!");
        }
    }

    private CampaignDetailResponse mapToDetailResponse(TTTaiTro c) {
        return CampaignDetailResponse.builder()
                .maBaiTaiTro(c.getMaBaiTaiTro())
                .tieuDe(c.getTieuDe())
                .noiDung(c.getNoiDung())
                .anhBia(c.getAnhBia())
                .mucTieu(c.getMucTieu())
                .tongTienDaNhan(c.getTongTienDaNhan())
                .trangThai(c.resolveEffectiveTrangThai())
                .lyDoTuChoi(c.getLyDoTuChoi())
                .maCanBo(c.getCanBo() != null ? c.getCanBo().getMaNguoiDung() : null)
                .tenCanBo(c.getCanBo() != null ? c.getCanBo().getHoTen() : null)
                .ngayBatDau(c.getNgayBatDau())
                .ngayKetThuc(c.getNgayKetThuc())
                .build();
    }
}
