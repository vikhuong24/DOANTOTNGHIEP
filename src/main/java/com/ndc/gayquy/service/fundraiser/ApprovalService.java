package com.ndc.gayquy.service.fundraiser;

import com.ndc.gayquy.common.enums.TrangThaiDeXuat;
import com.ndc.gayquy.common.enums.TrangThaiTaiTro;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.fundraiser.*;
import com.ndc.gayquy.entity.DeXuatTaiTro;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.entity.TaiTro;
import com.ndc.gayquy.entity.TTTaiTro;
import com.ndc.gayquy.repository.DeXuatTaiTroRepository;
import com.ndc.gayquy.repository.NguoiDungRepository;
import com.ndc.gayquy.repository.TaiTroRepository;
import com.ndc.gayquy.repository.TTTaiTroRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service("fundraiserApprovalService")
@RequiredArgsConstructor
public class ApprovalService {

    private final DeXuatTaiTroRepository deXuatTaiTroRepository;
    private final TaiTroRepository taiTroRepository;
    private final TTTaiTroRepository ttTaiTroRepository;
    private final NguoiDungRepository nguoiDungRepository;

    /**
     * 1.1 Lấy danh sách đề xuất tài trợ chờ duyệt
     */
    @Transactional(readOnly = true)
    public List<PendingProposalResponse> getPendingProposals() {
        List<TrangThaiDeXuat> pendingStatuses = List.of(TrangThaiDeXuat.CHODUYET);
        List<DeXuatTaiTro> list = deXuatTaiTroRepository.findByTrangThaiInOrderByNgayGuiDesc(pendingStatuses);

        return list.stream()
                .map(this::mapToProposalResponse)
                .collect(Collectors.toList());
    }

    /**
     * 1.2 Duyệt / Từ chối ĐỀ XUẤT TÀI TRỢ (Bảng DEXUATTAITRO)
     * Method: PUT /api/fundraiser/approvals/proposals/{id}
     * Body: { "trangthai": "DADUYET", "lydo": "..." }
     */
    @Transactional
    public PendingProposalResponse processProposalApproval(Long maDeXuat, Long canBoId, ApprovalDecisionRequest request) {
        DeXuatTaiTro deXuat = deXuatTaiTroRepository.findById(maDeXuat)
                .orElseThrow(() -> new AppException(ErrorCode.DE_XUAT_NOT_FOUND));

        if (deXuat.getTrangThai() != TrangThaiDeXuat.CHODUYET) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Chỉ có thể xử lý các đề xuất tài trợ đang ở trạng thái 'Chờ duyệt' (CHODUYET)!");
        }

        NguoiDung canBo = nguoiDungRepository.findById(canBoId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        String trangThaiStr = request.getTrangthai() != null ? request.getTrangthai().trim() : "";

        if (trangThaiStr.equalsIgnoreCase("DaDuyet") || trangThaiStr.equalsIgnoreCase("DADUYET")) {
            deXuat.setTrangThai(TrangThaiDeXuat.DADUYET);
            deXuat.setLyDoTuChoi(null);
            log.info("Cán bộ #{} đã PHÊ DUYỆT đề xuất tài trợ #{}", canBoId, maDeXuat);
        } else if (trangThaiStr.equalsIgnoreCase("TuChoi") || trangThaiStr.equalsIgnoreCase("TUCHOI") || trangThaiStr.equalsIgnoreCase("TU_CHOI")) {
            deXuat.setTrangThai(TrangThaiDeXuat.TUCHOI);
            String lyDo = request.getLydo() != null ? request.getLydo().trim() : null;
            deXuat.setLyDoTuChoi(lyDo);
            log.info("Cán bộ #{} đã TỪ CHỐI đề xuất tài trợ #{}, lý do: {}", canBoId, maDeXuat, lyDo);
        } else {
            throw new AppException(ErrorCode.INVALID_KEY, "Trạng thái quyết định không hợp lệ! Chỉ chấp nhận 'DADUYET' hoặc 'TUCHOI'.");
        }

        deXuat.setCanBo(canBo);
        deXuat.setNgayXuLy(LocalDateTime.now());

        DeXuatTaiTro saved = deXuatTaiTroRepository.save(deXuat);
        return mapToProposalResponse(saved);
    }

    /**
     * 2.1 Lấy danh sách đăng ký ủng hộ chờ duyệt / chờ xác nhận
     */
    @Transactional(readOnly = true)
    public List<PendingDonationResponse> getPendingDonations() {
        return getPendingDonations(null);
    }

    @Transactional(readOnly = true)
    public List<PendingDonationResponse> getPendingDonations(TrangThaiTaiTro trangThai) {
        TrangThaiTaiTro targetStatus = (trangThai != null) ? trangThai : TrangThaiTaiTro.CHODUYET;
        List<TrangThaiTaiTro> statuses = List.of(targetStatus);
        List<TaiTro> list = taiTroRepository.findByTrangThaiInOrderByNgayGuiDesc(statuses);

        return list.stream()
                .map(this::mapToDonationResponse)
                .collect(Collectors.toList());
    }

    /**
     * 2.2 Duyệt / Từ chối ĐĂNG KÝ TÀI TRỢ (Bảng TAITRO)
     * Method: PUT /api/fundraiser/approvals/donations/{id}
     * Body: { "trangthai": "DADUYET", "lydo": "..." }
     */
    @Transactional
    public PendingDonationResponse processDonationApproval(Long maTaiTro, Long canBoId, ApprovalDecisionRequest request) {
        TaiTro taiTro = taiTroRepository.findById(maTaiTro)
                .orElseThrow(() -> new AppException(ErrorCode.TAI_TRO_NOT_FOUND));

        if (taiTro.getTrangThai() != TrangThaiTaiTro.CHODUYET) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Chỉ có thể duyệt hoặc từ chối các đăng ký tài trợ đang ở trạng thái 'Chờ duyệt' (CHODUYET)!");
        }

        NguoiDung canBo = nguoiDungRepository.findById(canBoId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        String trangThaiStr = request.getTrangthai() != null ? request.getTrangthai().trim() : "";

        if (trangThaiStr.equalsIgnoreCase("DaDuyet") || trangThaiStr.equalsIgnoreCase("DADUYET")) {
            taiTro.setTrangThai(TrangThaiTaiTro.DADUYET);
            taiTro.setLyDo(null);
            if (request.getLydo() != null && !request.getLydo().isBlank()) {
                String ghiChuMoi = (taiTro.getGhiChu() != null ? taiTro.getGhiChu() + " | " : "") + request.getLydo().trim();
                taiTro.setGhiChu(ghiChuMoi);
            }
            log.info("Cán bộ #{} đã PHÊ DUYỆT đăng ký tài trợ #{} (chuyển sang DADUYET)", canBoId, maTaiTro);
        } else if (trangThaiStr.equalsIgnoreCase("TuChoi") || trangThaiStr.equalsIgnoreCase("TUCHOI") || trangThaiStr.equalsIgnoreCase("TU_CHOI")) {
            String lyDo = request.getLydo() != null ? request.getLydo().trim() : "";
            if (lyDo.isEmpty()) {
                throw new AppException(ErrorCode.INVALID_KEY, "Vui lòng nhập lý do từ chối đăng ký tài trợ!");
            }
            taiTro.setTrangThai(TrangThaiTaiTro.TUCHOI);
            taiTro.setLyDo(lyDo);
            log.info("Cán bộ #{} đã TỪ CHỐI đăng ký tài trợ #{}, lý do: {}", canBoId, maTaiTro, lyDo);
        } else {
            throw new AppException(ErrorCode.INVALID_KEY, "Trạng thái quyết định không hợp lệ! Chỉ chấp nhận 'DADUYET' hoặc 'TUCHOI'.");
        }

        taiTro.setCanBo(canBo);

        TaiTro saved = taiTroRepository.save(taiTro);
        return mapToDonationResponse(saved);
    }

    /**
     * 2.3 Yêu cầu Nhà hảo tâm bổ sung hoặc điều chỉnh minh chứng thanh toán
     * Method: PUT /api/fundraiser/approvals/donations/{id}/request-supplement
     */
    @Transactional
    public PendingDonationResponse requestSupplement(Long maTaiTro, Long canBoId, RequestSupplementRequest request) {
        TaiTro taiTro = taiTroRepository.findById(maTaiTro)
                .orElseThrow(() -> new AppException(ErrorCode.TAI_TRO_NOT_FOUND));

        if (taiTro.getTrangThai() != TrangThaiTaiTro.CHOXACNHAN) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Chỉ có thể yêu cầu bổ sung minh chứng khi khoản tài trợ đang ở trạng thái 'Chờ xác nhận' (CHOXACNHAN)!");
        }

        NguoiDung canBo = nguoiDungRepository.findById(canBoId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        String lyDo = request != null && request.getLydo() != null ? request.getLydo().trim() : "";
        if (lyDo.isEmpty()) {
            throw new AppException(ErrorCode.INVALID_KEY, "Vui lòng nhập lý do yêu cầu bổ sung hoặc điều chỉnh minh chứng!");
        }

        taiTro.setTrangThai(TrangThaiTaiTro.CANBOSUNG);
        taiTro.setLyDo(lyDo);
        taiTro.setCanBo(canBo);

        TaiTro saved = taiTroRepository.save(taiTro);
        log.info("Cán bộ #{} yêu cầu NHT bổ sung minh chứng cho tài trợ #{}, lý do: {}", canBoId, maTaiTro, lyDo);
        return mapToDonationResponse(saved);
    }

    /**
     * 3. API Xác nhận đã nhận tiền:
     * Chỉ được xác nhận "Đã nhận tiền" (DANHAN) khi trạng thái trước đó là "Chờ xác nhận" (CHOXACNHAN).
     * Cán bộ bắt buộc phải nhập số tiền thực tế đã nhận (soTienTt), không tự động lấy số tiền dự kiến.
     */
    @Transactional
    public ConfirmDonationResponse confirmDonation(Long maTaiTro, Long canBoId, ConfirmDonationRequest request) {
        log.info("Bắt đầu xác nhận nhận tiền tài trợ #{} bởi cán bộ #{}", maTaiTro, canBoId);

        TaiTro taiTro = taiTroRepository.findByIdForUpdate(maTaiTro)
                .orElseThrow(() -> new AppException(ErrorCode.TAI_TRO_NOT_FOUND));

        if (taiTro.getTrangThai() != TrangThaiTaiTro.CHOXACNHAN) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Chỉ được xác nhận đã nhận tiền (DANHAN) khi NHT đã gửi minh chứng và đơn đang ở trạng thái 'Chờ xác nhận' (CHOXACNHAN)!");
        }

        NguoiDung canBo = nguoiDungRepository.findById(canBoId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        if (request == null || request.getSoTienTt() == null || request.getSoTienTt().compareTo(BigDecimal.ZERO) <= 0) {
            throw new AppException(ErrorCode.INVALID_AMOUNT, "Vui lòng nhập số tiền thực tế nhà trường đã nhận (lớn hơn 0)!");
        }

        BigDecimal soTienTt = request.getSoTienTt();

        boolean diffFromExpected = taiTro.getSoTienDk() != null && soTienTt.compareTo(taiTro.getSoTienDk()) != 0;

        if (diffFromExpected && (request.getGhiChu() == null || request.getGhiChu().isBlank())) {
            throw new AppException(ErrorCode.INVALID_KEY,
                    "Số tiền thực nhận khác với số tiền đăng ký, vui lòng nhập lý do/ghi chú đối soát!");
        }

        LocalDateTime ngayNhan = LocalDateTime.now();
        String ghiChuMoi = taiTro.getGhiChu();
        if (request.getGhiChu() != null && !request.getGhiChu().isBlank()) {
            ghiChuMoi = (taiTro.getGhiChu() != null ? taiTro.getGhiChu() + " | " : "") + request.getGhiChu().trim();
        }

        // 1. Cập nhật nguyên tử (atomic conditional update) chỉ khi vẫn đang là CHOXACNHAN
        int updatedTaiTro = taiTroRepository.markAsReceivedIfPendingConfirm(maTaiTro, soTienTt, canBo, ngayNhan, ghiChuMoi);
        if (updatedTaiTro == 0) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Khoản tài trợ này đã được xác nhận hoặc trạng thái đã thay đổi trước đó!");
        }

        // 2. Bắt buộc cộng dồn soitentt vào cột tongtiendanhan của TT_TAITRO (chỉ chạy đúng 1 lần)
        Long maBaiTaiTro = taiTro.getBaiTaiTro().getMaBaiTaiTro();
        int affectedRows = ttTaiTroRepository.congDonTongTienDaNhan(maBaiTaiTro, soTienTt);
        if (affectedRows == 0) {
            throw new AppException(ErrorCode.BAI_TAI_TRO_NOT_FOUND, "Không tìm thấy bài tài trợ để cộng dồn tiền!");
        }

        log.info("Cán bộ #{} đã xác nhận nhận tiền cho tài trợ #{}, cộng dồn {} VNĐ vào bài tài trợ #{}",
                canBoId, maTaiTro, soTienTt, maBaiTaiTro);

        // Lấy lại thông tin bài tài trợ đã được cập nhật
        TTTaiTro baiTaiTro = ttTaiTroRepository.findById(maBaiTaiTro).orElse(null);
        BigDecimal tongTienMoi = (baiTaiTro != null) ? baiTaiTro.getTongTienDaNhan() : BigDecimal.ZERO;

        return ConfirmDonationResponse.builder()
                .maTaiTro(taiTro.getMaTaiTro())
                .maBaiTaiTro(maBaiTaiTro)
                .tieuDeBaiTaiTro(baiTaiTro != null ? baiTaiTro.getTieuDe() : null)
                .soTienTt(soTienTt)
                .tongTienDaNhanMoi(tongTienMoi)
                .trangThai(TrangThaiTaiTro.DANHAN)
                .maCanBo(canBo.getMaNguoiDung())
                .tenCanBo(canBo.getHoTen())
                .ngayNhan(ngayNhan)
                .ghiChu(ghiChuMoi)
                .build();
    }

    private PendingProposalResponse mapToProposalResponse(DeXuatTaiTro d) {
        NguoiDung u = d.getNguoiDung();
        TTTaiTro b = d.getBaiTaiTro();
        return PendingProposalResponse.builder()
                .maDeXuat(d.getMaDeXuat())
                .maNguoiDung(u != null ? u.getMaNguoiDung() : null)
                .tenNguoiDung(u != null ? u.getHoTen() : null)
                .sdtNguoiDung(u != null ? u.getSdt() : null)
                .emailNguoiDung(u != null ? u.getEmail() : null)
                .maBaiTaiTro(b != null ? b.getMaBaiTaiTro() : null)
                .tieuDeBaiTaiTro(b != null ? b.getTieuDe() : null)
                .tieuDe(d.getTieuDe())
                .soTienDx(d.getSoTienDx())
                .mucDichSd(d.getMucDichSd())
                .trangThai(d.getTrangThai())
                .ngayGui(d.getNgayGui())
                .ngayXuLy(d.getNgayXuLy())
                .lyDoTuChoi(d.getLyDoTuChoi())
                .build();
    }

    private PendingDonationResponse mapToDonationResponse(TaiTro t) {
        NguoiDung u = t.getNguoiDung();
        TTTaiTro b = t.getBaiTaiTro();
        return PendingDonationResponse.builder()
                .maTaiTro(t.getMaTaiTro())
                .maNguoiDung(u != null ? u.getMaNguoiDung() : null)
                .tenNguoiDung(u != null ? u.getHoTen() : null)
                .sdtNguoiDung(u != null ? u.getSdt() : null)
                .emailNguoiDung(u != null ? u.getEmail() : null)
                .maBaiTaiTro(b != null ? b.getMaBaiTaiTro() : null)
                .tieuDeBaiTaiTro(b != null ? b.getTieuDe() : null)
                .tenHienThi(t.getTenHienThi())
                .soTienDk(t.getSoTienDk())
                .soTienTt(t.getSoTienTt())
                .anhGiaoDich(t.getAnhGiaoDich())
                .trangThai(t.getTrangThai())
                .ghiChu(t.getGhiChu())
                .lyDo(t.getLyDo())
                .ngayGui(t.getNgayGui())
                .build();
    }
}
