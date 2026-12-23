package com.ndc.gayquy.service.donor;

import com.ndc.gayquy.common.enums.TrangThaiBaiDang;
import com.ndc.gayquy.common.enums.TrangThaiDeXuat;
import com.ndc.gayquy.common.enums.TrangThaiTaiTro;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.config.PaymentProperties;
import com.ndc.gayquy.dto.donor.*;
import com.ndc.gayquy.entity.*;
import com.ndc.gayquy.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DonationService {

    private final TaiTroRepository taiTroRepository;
    private final DeXuatTaiTroRepository deXuatTaiTroRepository;
    private final TTTaiTroRepository ttTaiTroRepository;
    private final NguoiDungRepository nguoiDungRepository;
    private final MinhChungRepository minhChungRepository;
    private final PaymentProperties paymentProperties;

    /**
     * 2. POST /api/donor/donations/register
     * Tạo TAITRO (trangthai = 'CHODUYET').
     * Không yêu cầu ảnh giao dịch hay thông tin thanh toán ở bước đăng ký.
     */
    @Transactional
    public Long registerDonation(Long userId, DonationRegisterRequest request) {
        NguoiDung donor = nguoiDungRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        TTTaiTro campaign = ttTaiTroRepository.findById(request.getMaBaiTaiTro())
                .orElseThrow(() -> new AppException(ErrorCode.BAI_TAI_TRO_NOT_FOUND));

        TrangThaiBaiDang effectiveStatus = campaign.resolveEffectiveTrangThai();
        if (effectiveStatus == TrangThaiBaiDang.KETTHUC) {
            if (campaign.getTrangThai() == TrangThaiBaiDang.DADUYET) {
                campaign.setTrangThai(TrangThaiBaiDang.KETTHUC);
                ttTaiTroRepository.save(campaign);
            }
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION, "Bài đăng này đã kết thúc, không thể đăng ký ủng hộ!");
        }
        if (effectiveStatus != TrangThaiBaiDang.DADUYET) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION, "Bài đăng gây quỹ chưa được phê duyệt công khai, không thể đăng ký ủng hộ!");
        }

        if (request.getSoTienDk() == null || request.getSoTienDk().compareTo(BigDecimal.ZERO) <= 0) {
            throw new AppException(ErrorCode.INVALID_AMOUNT, "Số tiền đăng ký ủng hộ phải lớn hơn 0!");
        }

        String tenHienThi = donor.getHoTen();
        if (request.getTenHienThi() != null && !request.getTenHienThi().trim().isEmpty() && !request.getTenHienThi().trim().equalsIgnoreCase("string")) {
            tenHienThi = request.getTenHienThi().trim();
        }

        String ghiChu = (request.getGhiChu() != null && !request.getGhiChu().trim().equalsIgnoreCase("string"))
                ? request.getGhiChu().trim() : null;

        TaiTro taiTro = TaiTro.builder()
                .nguoiDung(donor)
                .baiTaiTro(campaign)
                .tenHienThi(tenHienThi)
                .soTienDk(request.getSoTienDk())
                .soTienTt(BigDecimal.ZERO)
                .anhGiaoDich(null)
                .trangThai(TrangThaiTaiTro.CHODUYET)
                .ghiChu(ghiChu)
                .ngayGui(LocalDateTime.now())
                .build();

        TaiTro saved = taiTroRepository.save(taiTro);
        log.info("Nhà hảo tâm #{} đã đăng ký ủng hộ {} VNĐ cho bài gây quỹ #{} (CHODUYET)",
                userId, request.getSoTienDk(), campaign.getMaBaiTaiTro());
        return saved.getMaTaiTro();
    }

    /**
     * 3. POST /api/donor/donations/propose
     * Tạo DEXUATTAITRO (trangthai = 'ChoDuyet' / 'CHO_DUYET').
     * Input: mabaitaitro, tieude, soitendx, mucdichsd.
     */
    @Transactional
    public Long proposeDonation(Long userId, DonationProposeRequest request) {
        NguoiDung donor = nguoiDungRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        if (request.getSoTienDx() == null || request.getSoTienDx().compareTo(BigDecimal.ZERO) <= 0) {
            throw new AppException(ErrorCode.INVALID_AMOUNT, "Số tiền đề xuất tài trợ phải lớn hơn 0!");
        }

        TTTaiTro campaign = null;
        if (request.getMaBaiTaiTro() != null) {
            campaign = ttTaiTroRepository.findById(request.getMaBaiTaiTro())
                    .orElseThrow(() -> new AppException(ErrorCode.BAI_TAI_TRO_NOT_FOUND));
            TrangThaiBaiDang effectiveStatus = campaign.resolveEffectiveTrangThai();
            if (effectiveStatus == TrangThaiBaiDang.KETTHUC) {
                throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION, "Bài đăng này đã kết thúc, không thể đề xuất tài trợ vào bài đăng này!");
            }
            if (effectiveStatus != TrangThaiBaiDang.DADUYET) {
                throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION, "Chỉ có thể gắn đề xuất tài trợ vào bài đăng đã được phê duyệt công khai!");
            }
        }

        DeXuatTaiTro deXuat = DeXuatTaiTro.builder()
                .nguoiDung(donor)
                .baiTaiTro(campaign)
                .tieuDe(request.getTieuDe().trim())
                .soTienDx(request.getSoTienDx())
                .mucDichSd(request.getMucDichSd().trim())
                .trangThai(TrangThaiDeXuat.CHODUYET)
                .ngayGui(LocalDateTime.now())
                .build();

        DeXuatTaiTro saved = deXuatTaiTroRepository.save(deXuat);
        log.info("Nhà hảo tâm #{} đã gửi đề xuất tài trợ #{} số tiền {}",
                userId, saved.getMaDeXuat(), request.getSoTienDx());
        return saved.getMaDeXuat();
    }

    /**
     * 4. GET /api/donor/campaigns/progress
     * Danh sách bài đăng đã ủng hộ + tiến độ bài đăng + minh chứng.
     */
    @Transactional(readOnly = true)
    public List<CampaignProgressResponse> getCampaignsProgress(Long userId) {
        List<TaiTro> donorDonations = taiTroRepository.findByNguoiDung_MaNguoiDung(userId);

        // Nhóm các lượt ủng hộ theo bài tài trợ
        Map<TTTaiTro, List<TaiTro>> campaignMap = donorDonations.stream()
                .filter(t -> t.getBaiTaiTro() != null)
                .collect(Collectors.groupingBy(TaiTro::getBaiTaiTro));

        // Batch-load toàn bộ minh chứng của các chiến dịch để tránh N+1 query
        List<Long> campaignIds = campaignMap.keySet().stream()
                .map(TTTaiTro::getMaBaiTaiTro)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<Long, List<MinhChung>> evidencesByCampaign = campaignIds.isEmpty()
                ? Collections.emptyMap()
                : minhChungRepository.findByBaiTaiTro_MaBaiTaiTroIn(campaignIds).stream()
                        .filter(m -> m.getBaiTaiTro() != null)
                        .collect(Collectors.groupingBy(m -> m.getBaiTaiTro().getMaBaiTaiTro()));

        List<CampaignProgressResponse> result = new ArrayList<>();

        for (Map.Entry<TTTaiTro, List<TaiTro>> entry : campaignMap.entrySet()) {
            TTTaiTro campaign = entry.getKey();
            List<TaiTro> donations = entry.getValue();

            // Tính tổng tiền donor này đã đóng góp thành công cho chiến dịch này
            BigDecimal totalDonatedByMe = donations.stream()
                    .filter(t -> t.getTrangThai() == TrangThaiTaiTro.DANHAN)
                    .map(TaiTro::getSoTienTt)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // Tính % hoàn thành của bài tài trợ
            BigDecimal mucTieu = campaign.getMucTieu() != null ? campaign.getMucTieu() : BigDecimal.ZERO;
            BigDecimal daNhan = campaign.getTongTienDaNhan() != null ? campaign.getTongTienDaNhan() : BigDecimal.ZERO;
            double percent = 0.0;
            if (mucTieu.compareTo(BigDecimal.ZERO) > 0) {
                percent = daNhan.divide(mucTieu, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).doubleValue();
            }

            List<MinhChung> minhChungs = evidencesByCampaign.getOrDefault(
                    campaign.getMaBaiTaiTro(), Collections.emptyList());
            List<MinhChungItemResponse> minhChungDtos = minhChungs.stream()
                    .map(m -> MinhChungItemResponse.builder()
                            .maMinhChung(m.getMaMinhChung())
                            .loaiTaiLieu(m.getLoaiTaiLieu())
                            .duongDanTep(m.getDuongDanTep())
                            .moTa(m.getMoTa())
                            .ngayTaiLen(m.getNgayTaiLen())
                            .build())
                    .collect(Collectors.toList());

            result.add(CampaignProgressResponse.builder()
                    .maBaiTaiTro(campaign.getMaBaiTaiTro())
                    .tieuDe(campaign.getTieuDe())
                    .anhBia(campaign.getAnhBia())
                    .mucTieu(campaign.getMucTieu())
                    .tongTienDaNhan(campaign.getTongTienDaNhan())
                    .phanTramHoanThanh(percent)
                    .trangThai(campaign.resolveEffectiveTrangThai())
                    .tongTienToiDaDongGop(totalDonatedByMe)
                    .danhSachMinhChung(minhChungDtos)
                    .build());
        }

        return result;
    }

    /**
     * 5. GET /api/donor/donations/history
     * Lịch sử đóng góp (từ TAITRO và DEXUATTAITRO).
     */
    @Transactional(readOnly = true)
    public DonationHistoryResponse getDonationHistory(Long userId) {
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        List<TaiTro> taiTros = taiTroRepository.findByNguoiDungIdOrderByNgayGuiDesc(userId);
        List<DeXuatTaiTro> deXuats = deXuatTaiTroRepository.findByNguoiDungIdOrderByNgayGuiDesc(userId);

        BigDecimal tongTienThanhCong = taiTros.stream()
                .filter(t -> t.getTrangThai() == TrangThaiTaiTro.DANHAN)
                .map(TaiTro::getSoTienTt)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<DonationHistoryResponse.TaiTroHistoryItem> taiTroItems = taiTros.stream()
                .map(t -> DonationHistoryResponse.TaiTroHistoryItem.builder()
                        .maTaiTro(t.getMaTaiTro())
                        .maBaiTaiTro(t.getBaiTaiTro() != null ? t.getBaiTaiTro().getMaBaiTaiTro() : null)
                        .tieuDeBaiTaiTro(t.getBaiTaiTro() != null ? t.getBaiTaiTro().getTieuDe() : null)
                        .tenHienThi(t.getTenHienThi())
                        .soTienDk(t.getSoTienDk())
                        .soTienTt(t.getSoTienTt())
                        .anhGiaoDich(t.getAnhGiaoDich())
                        .trangThai(t.getTrangThai())
                        .ghiChu(t.getGhiChu())
                        .lyDo(t.getLyDo())
                        .ngayGui(t.getNgayGui())
                        .ngayNhan(t.getNgayNhan())
                        .thongTinThanhToan(buildPaymentInfo(t))
                        .build())
                .collect(Collectors.toList());

        List<DonationHistoryResponse.DeXuatHistoryItem> deXuatItems = deXuats.stream()
                .map(d -> DonationHistoryResponse.DeXuatHistoryItem.builder()
                        .maDeXuat(d.getMaDeXuat())
                        .maBaiTaiTro(d.getBaiTaiTro() != null ? d.getBaiTaiTro().getMaBaiTaiTro() : null)
                        .tieuDeBaiTaiTro(d.getBaiTaiTro() != null ? d.getBaiTaiTro().getTieuDe() : null)
                        .tieuDe(d.getTieuDe())
                        .soTienDx(d.getSoTienDx())
                        .mucDichSd(d.getMucDichSd())
                        .trangThai(d.getTrangThai())
                        .lyDoTuChoi(d.getLyDoTuChoi())
                        .ngayGui(d.getNgayGui())
                        .ngayXuLy(d.getNgayXuLy())
                        .build())
                .collect(Collectors.toList());

        return DonationHistoryResponse.builder()
                .tongTienDongGopThanhCong(tongTienThanhCong)
                .danhSachDongGop(taiTroItems)
                .danhSachDeXuat(deXuatItems)
                .build();
    }

    /**
     * 6. GET /api/donor/donations/approved
     * Lấy danh sách đăng ký tài trợ đã được duyệt và các bước tiếp theo (DADUYET, CANBOSUNG, CHOXACNHAN, DANHAN).
     */
    @Transactional(readOnly = true)
    public List<DonorDonationDetailResponse> getApprovedDonations(Long userId, TrangThaiTaiTro filterStatus) {
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }
        List<TrangThaiTaiTro> statuses = filterStatus != null
                ? List.of(filterStatus)
                : List.of(TrangThaiTaiTro.DADUYET, TrangThaiTaiTro.CANBOSUNG, TrangThaiTaiTro.CHOXACNHAN, TrangThaiTaiTro.DANHAN);
        return taiTroRepository.findByNguoiDung_MaNguoiDungAndTrangThaiInOrderByNgayGuiDesc(userId, statuses)
                .stream()
                .map(this::mapToDonorDetailResponse)
                .collect(Collectors.toList());
    }

    /**
     * 7. GET /api/donor/donations/{id}
     * Xem chi tiết một đăng ký tài trợ thuộc tài khoản NHT hiện tại.
     */
    @Transactional(readOnly = true)
    public DonorDonationDetailResponse getDonationDetail(Long userId, Long maTaiTro) {
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }
        TaiTro taiTro = taiTroRepository.findById(maTaiTro)
                .orElseThrow(() -> new AppException(ErrorCode.TAI_TRO_NOT_FOUND));
        if (taiTro.getNguoiDung() == null || !Objects.equals(taiTro.getNguoiDung().getMaNguoiDung(), userId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Bạn không có quyền xem đăng ký tài trợ này!");
        }
        return mapToDonorDetailResponse(taiTro);
    }

    /**
     * 8. PUT /api/donor/donations/{id}/proof
     * NHT tải lên ảnh minh chứng thanh toán và số tiền khai báo đã chuyển.
     * Chỉ cho phép khi trạng thái là DADUYET hoặc CANBOSUNG.
     */
    @Transactional
    public DonorDonationDetailResponse submitPaymentProof(Long userId, Long maTaiTro, SubmitPaymentProofRequest request) {
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }
        TaiTro taiTro = taiTroRepository.findByIdForUpdate(maTaiTro)
                .orElseThrow(() -> new AppException(ErrorCode.TAI_TRO_NOT_FOUND));
        if (taiTro.getNguoiDung() == null || !Objects.equals(taiTro.getNguoiDung().getMaNguoiDung(), userId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Bạn không có quyền cập nhật minh chứng cho đăng ký tài trợ này!");
        }
        if (taiTro.getTrangThai() != TrangThaiTaiTro.DADUYET && taiTro.getTrangThai() != TrangThaiTaiTro.CANBOSUNG) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Chỉ được tải ảnh minh chứng khi đăng ký đã được cán bộ phê duyệt (DADUYET) hoặc yêu cầu bổ sung (CANBOSUNG)!");
        }
        if (request.getAnhGiaoDich() == null || request.getAnhGiaoDich().isBlank()) {
            throw new AppException(ErrorCode.INVALID_KEY, "Vui lòng tải lên ảnh minh chứng giao dịch chuyển khoản!");
        }

        taiTro.setAnhGiaoDich(request.getAnhGiaoDich().trim());
        taiTro.setTrangThai(TrangThaiTaiTro.CHOXACNHAN);
        taiTro.setLyDo(null);
        if (request.getGhiChu() != null && !request.getGhiChu().isBlank()) {
            taiTro.setGhiChu(request.getGhiChu().trim());
        }

        TaiTro saved = taiTroRepository.save(taiTro);
        log.info("Nhà hảo tâm #{} đã gửi minh chứng thanh toán cho tài trợ #{} -> CHOXACNHAN",
                userId, maTaiTro);
        return mapToDonorDetailResponse(saved);
    }

    private PaymentInfoResponse buildPaymentInfo(TaiTro t) {
        if (t == null || t.getTrangThai() == TrangThaiTaiTro.CHODUYET || t.getTrangThai() == TrangThaiTaiTro.TUCHOI) {
            return null;
        }
        PaymentProperties props = (paymentProperties != null) ? paymentProperties : new PaymentProperties();
        Long maBai = t.getBaiTaiTro() != null ? t.getBaiTaiTro().getMaBaiTaiTro() : 0L;
        String noiDung = String.format("%s %d DUAN%d",
                props.getTransferPrefix() != null ? props.getTransferPrefix().trim() : "TT",
                t.getMaTaiTro(),
                maBai);
        return PaymentInfoResponse.builder()
                .tenNganHang(props.getBankName())
                .soTaiKhoan(props.getAccountNumber())
                .chuTaiKhoan(props.getAccountHolder())
                .noiDungChuyenKhoan(noiDung)
                .build();
    }

    private DonorDonationDetailResponse mapToDonorDetailResponse(TaiTro t) {
        TTTaiTro b = t.getBaiTaiTro();
        return DonorDonationDetailResponse.builder()
                .maTaiTro(t.getMaTaiTro())
                .maBaiTaiTro(b != null ? b.getMaBaiTaiTro() : null)
                .tieuDeBaiTaiTro(b != null ? b.getTieuDe() : null)
                .anhBiaBaiTaiTro(b != null ? b.getAnhBia() : null)
                .mucTieuBaiTaiTro(b != null ? b.getMucTieu() : null)
                .tongTienDaNhanBaiTaiTro(b != null ? b.getTongTienDaNhan() : null)
                .tenHienThi(t.getTenHienThi())
                .soTienDk(t.getSoTienDk())
                .soTienTt(t.getSoTienTt())
                .anhGiaoDich(t.getAnhGiaoDich())
                .trangThai(t.getTrangThai())
                .ghiChu(t.getGhiChu())
                .lyDo(t.getLyDo())
                .ngayGui(t.getNgayGui())
                .ngayNhan(t.getNgayNhan())
                .thongTinThanhToan(buildPaymentInfo(t))
                .build();
    }
}
