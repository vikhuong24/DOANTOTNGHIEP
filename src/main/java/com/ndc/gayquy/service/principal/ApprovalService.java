package com.ndc.gayquy.service.principal;

import com.ndc.gayquy.common.enums.TrangThaiBaiDang;
import com.ndc.gayquy.common.enums.TrangThaiDotPhanBo;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.principal.*;
import com.ndc.gayquy.entity.*;
import com.ndc.gayquy.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service("principalApprovalService")
@RequiredArgsConstructor
public class ApprovalService {

    private final TTTaiTroRepository ttTaiTroRepository;
    private final DotPhanBoRepository dotPhanBoRepository;
    private final CTPhanBoRepository ctPhanBoRepository;
    private final NguoiDungRepository nguoiDungRepository;

    // ==========================================
    // 1. DUYỆT BÀI ĐĂNG KÊU GỌI (TT_TAITRO)
    // ==========================================

    /**
     * 1.1 Lấy danh sách bài đăng gây quỹ chờ duyệt (trangthai = 'ChoDuyet' hoặc 'CHO_DUYET')
     */
    @Transactional(readOnly = true)
    public List<PrincipalCampaignResponse> getPendingCampaigns() {
        List<TrangThaiBaiDang> pendingStatuses = List.of(
                TrangThaiBaiDang.CHODUYET
        );
        List<TTTaiTro> list = ttTaiTroRepository.findByTrangThaiInOrderByMaBaiTaiTroDesc(pendingStatuses);

        return list.stream()
                .map(this::mapToCampaignResponse)
                .collect(Collectors.toList());
    }

    /**
     * 1.2 Hiệu trưởng phê duyệt (DADUYET) hoặc từ chối (TUCHOI) bài đăng
     */
    @Transactional
    public PrincipalCampaignResponse decideCampaign(Long maBaiTaiTro, Long hieuTruongId, PrincipalDecisionRequest request) {
        TTTaiTro campaign = ttTaiTroRepository.findByIdForUpdate(maBaiTaiTro)
                .orElseThrow(() -> new AppException(ErrorCode.BAI_TAI_TRO_NOT_FOUND));

        if (campaign.getTrangThai() == TrangThaiBaiDang.KETTHUC) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION, "Bài đăng đã kết thúc, không thể phê duyệt hoặc từ chối!");
        }

        if (campaign.getTrangThai() != TrangThaiBaiDang.CHODUYET) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Chỉ có thể phê duyệt hoặc từ chối bài đăng đang ở trạng thái 'Chờ duyệt' (CHODUYET)!");
        }

        NguoiDung hieuTruong = nguoiDungRepository.findById(hieuTruongId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        String decision = request.getTrangthai() != null ? request.getTrangthai().trim() : "";

        if (decision.equalsIgnoreCase("DADUYET")) {
            campaign.setTrangThai(TrangThaiBaiDang.DADUYET);
            campaign.setLyDoTuChoi(null);
            log.info("Hiệu trưởng #{} đã PHÊ DUYỆT bài đăng kêu gọi #{}", hieuTruongId, maBaiTaiTro);
        } else if (decision.equalsIgnoreCase("TUCHOI") || decision.equalsIgnoreCase("TU_CHOI")) {
            campaign.setTrangThai(TrangThaiBaiDang.TUCHOI);
            campaign.setLyDoTuChoi(request.getLydo() != null && !request.getLydo().isBlank() ? request.getLydo().trim() : null);
            log.info("Hiệu trưởng #{} đã TỪ CHỐI bài đăng kêu gọi #{}, lý do: {}",
                    hieuTruongId, maBaiTaiTro, request.getLydo());
        } else {
            throw new AppException(ErrorCode.INVALID_KEY, "Trạng thái quyết định không hợp lệ! Chỉ chấp nhận 'DADUYET' hoặc 'TUCHOI'.");
        }

        campaign.setHieuTruong(hieuTruong);
        TTTaiTro saved = ttTaiTroRepository.save(campaign);

        return mapToCampaignResponse(saved);
    }

    // ==========================================
    // 2. DUYỆT ĐỢT PHÂN BỔ KINH PHÍ (DOTPHANBO)
    // ==========================================

    /**
     * 2.1 Lấy danh sách đợt phân bổ chờ duyệt (trangthai = 'CHODUYET')
     */
    @Transactional(readOnly = true)
    public List<PrincipalDistributionResponse> getPendingDistributions() {
        List<TrangThaiDotPhanBo> pendingStatuses = List.of(
                TrangThaiDotPhanBo.CHODUYET
        );
        List<DotPhanBo> list = dotPhanBoRepository.findByTrangThaiInOrderByMaDotPhanBoDesc(pendingStatuses);

        if (list.isEmpty()) return List.of();
        var ids = list.stream().map(DotPhanBo::getMaDotPhanBo).toList();
        var byBatch = ctPhanBoRepository.findByDotPhanBo_MaDotPhanBoIn(ids).stream()
                .collect(Collectors.groupingBy(ct -> ct.getDotPhanBo().getMaDotPhanBo()));
        return list.stream()
                .map(dot -> mapToDistributionResponse(dot, byBatch.getOrDefault(dot.getMaDotPhanBo(), List.of())))
                .collect(Collectors.toList());
    }

    /**
     * 2.2 Hiệu trưởng phê duyệt (DADUYET) hoặc từ chối đợt phân bổ
     */
    @Transactional
    public PrincipalDistributionResponse decideDistribution(Long maDotPhanBo, Long hieuTruongId, PrincipalDecisionRequest request) {
        DotPhanBo dotPhanBo = dotPhanBoRepository.findByIdForUpdate(maDotPhanBo)
                .orElseThrow(() -> new AppException(ErrorCode.DOT_PHAN_BO_NOT_FOUND));

        if (dotPhanBo.getTrangThai() != TrangThaiDotPhanBo.CHODUYET) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Chỉ có thể phê duyệt hoặc từ chối đợt phân bổ đang ở trạng thái 'Chờ duyệt' (CHODUYET)!");
        }

        NguoiDung hieuTruong = nguoiDungRepository.findById(hieuTruongId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        String decision = request.getTrangthai() != null ? request.getTrangthai().trim() : "";

        if (decision.equalsIgnoreCase("DADUYET")) {
            dotPhanBo.setTrangThai(TrangThaiDotPhanBo.DADUYET);
            dotPhanBo.setLyDoTuChoi(null);
            log.info("Hiệu trưởng #{} đã PHÊ DUYỆT đợt phân bổ kinh phí #{}", hieuTruongId, maDotPhanBo);
        } else if (decision.equalsIgnoreCase("TUCHOI") || decision.equalsIgnoreCase("TU_CHOI")) {
            dotPhanBo.setTrangThai(TrangThaiDotPhanBo.TUCHOI);
            dotPhanBo.setLyDoTuChoi(request.getLydo() != null && !request.getLydo().isBlank() ? request.getLydo().trim() : null);
            log.info("Hiệu trưởng #{} đã TỪ CHỐI đợt phân bổ kinh phí #{}, lý do: {}",
                    hieuTruongId, maDotPhanBo, request.getLydo());
        } else {
            throw new AppException(ErrorCode.INVALID_KEY, "Trạng thái quyết định không hợp lệ! Chỉ chấp nhận 'DADUYET' hoặc 'TUCHOI'.");
        }

        dotPhanBo.setHieuTruong(hieuTruong);
        DotPhanBo saved = dotPhanBoRepository.save(dotPhanBo);

        List<CTPhanBo> details = ctPhanBoRepository.findByDotPhanBo_MaDotPhanBo(saved.getMaDotPhanBo());
        return mapToDistributionResponse(saved, details);
    }

    private PrincipalCampaignResponse mapToCampaignResponse(TTTaiTro c) {
        NguoiDung canBo = c.getCanBo();
        NguoiDung ht = c.getHieuTruong();

        return PrincipalCampaignResponse.builder()
                .maBaiTaiTro(c.getMaBaiTaiTro())
                .tieuDe(c.getTieuDe())
                .noiDung(c.getNoiDung())
                .anhBia(c.getAnhBia())
                .mucTieu(c.getMucTieu())
                .tongTienDaNhan(c.getTongTienDaNhan())
                .trangThai(c.getTrangThai())
                .lyDoTuChoi(c.getLyDoTuChoi())
                .maCanBo(canBo != null ? canBo.getMaNguoiDung() : null)
                .tenCanBo(canBo != null ? canBo.getHoTen() : null)
                .maHieuTruong(ht != null ? ht.getMaNguoiDung() : null)
                .tenHieuTruong(ht != null ? ht.getHoTen() : null)
                .ngayBatDau(c.getNgayBatDau())
                .ngayKetThuc(c.getNgayKetThuc())
                .build();
    }

    private PrincipalDistributionResponse mapToDistributionResponse(DotPhanBo dot, List<CTPhanBo> details) {
        TTTaiTro bai = dot.getBaiTaiTro();
        NguoiDung canBo = dot.getCanBo();
        NguoiDung ht = dot.getHieuTruong();

        List<PrincipalDistributionDetailResponse> detailList = null;
        if (details != null) {
            detailList = details.stream().map(ct -> {
                HocSinh hs = ct.getHocSinh();
                return PrincipalDistributionDetailResponse.builder()
                        .maChiTietPhanBo(ct.getMaChiTietPhanBo())
                        .maHocSinh(hs != null ? hs.getMaHocSinh() : null)
                        .tenHocSinh(hs != null ? hs.getHoTen() : "Hạng mục dùng chung")
                        .lop(hs != null ? hs.getLop() : null)
                        .soTien(ct.getSoTien())
                        .nguoiNhan(ct.getNguoiNhan())
                        .ngayNhan(ct.getNgayNhan())
                        .ghiChu(ct.getGhiChu())
                        .build();
            }).collect(Collectors.toList());
        }

        return PrincipalDistributionResponse.builder()
                .maDotPhanBo(dot.getMaDotPhanBo())
                .maBaiTaiTro(bai != null ? bai.getMaBaiTaiTro() : null)
                .tieuDeBaiTaiTro(bai != null ? bai.getTieuDe() : null)
                .tenDot(dot.getTenDot())
                .tongTien(dot.getTongTien())
                .ngayTrao(dot.getNgayTrao())
                .trangThai(dot.getTrangThai())
                .lyDoTuChoi(dot.getLyDoTuChoi())
                .maCanBo(canBo != null ? canBo.getMaNguoiDung() : null)
                .tenCanBo(canBo != null ? canBo.getHoTen() : null)
                .maHieuTruong(ht != null ? ht.getMaNguoiDung() : null)
                .tenHieuTruong(ht != null ? ht.getHoTen() : null)
                .chiTietPhanBo(detailList)
                .build();
    }
}
