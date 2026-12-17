package com.ndc.gayquy.service.fundraiser;

import com.ndc.gayquy.common.enums.TrangThaiBaiDang;
import com.ndc.gayquy.common.enums.TrangThaiDotPhanBo;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.fundraiser.*;
import com.ndc.gayquy.entity.*;
import com.ndc.gayquy.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service("fundraiserDistributionService")
@RequiredArgsConstructor
public class DistributionService {

    private final DotPhanBoRepository dotPhanBoRepository;
    private final CTPhanBoRepository ctPhanBoRepository;
    private final TTTaiTroRepository ttTaiTroRepository;
    private final HocSinhRepository hocSinhRepository;
    private final NguoiDungRepository nguoiDungRepository;

    /**
     * 4.1 Tạo đợt phân bổ (DOTPHANBO) và chi tiết (CT_PHANBO) với trangthai='ChoDuyet'
     */
    @Transactional
    public DistributionResponse createDistribution(Long canBoId, CreateDistributionRequest request) {
        log.info("Cán bộ #{} bắt đầu lập đợt phân bổ: {}", canBoId, request.getTenDot());

        NguoiDung canBo = nguoiDungRepository.findById(canBoId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        TTTaiTro baiTaiTro = ttTaiTroRepository.findByIdForUpdate(request.getMaBaiTaiTro())
                .orElseThrow(() -> new AppException(ErrorCode.BAI_TAI_TRO_NOT_FOUND));

        if (baiTaiTro.getTrangThai() != TrangThaiBaiDang.DADUYET && baiTaiTro.getTrangThai() != TrangThaiBaiDang.KETTHUC) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Chỉ có thể lập kế hoạch phân bổ kinh phí cho bài gây quỹ đã duyệt hoặc đã hoàn thành!");
        }

        if (request.getChiTietPhanBo() == null || request.getChiTietPhanBo().isEmpty()) {
            throw new AppException(ErrorCode.INVALID_KEY, "Danh sách học sinh nhận phân bổ không được để trống!");
        }

        // Tối ưu: Lấy trước toàn bộ học sinh bằng 1 câu truy vấn batch findAllById
        List<Long> studentIds = request.getChiTietPhanBo().stream()
                .map(DistributionDetailItemRequest::getMaHocSinh)
                .collect(Collectors.toList());
        Map<Long, HocSinh> studentMap = hocSinhRepository.findAllById(studentIds).stream()
                .collect(Collectors.toMap(HocSinh::getMaHocSinh, h -> h));

        BigDecimal tongTien = BigDecimal.ZERO;
        List<HocSinh> hocSinhList = new ArrayList<>();

        for (DistributionDetailItemRequest item : request.getChiTietPhanBo()) {
            if (item.getSoTien() == null || item.getSoTien().compareTo(BigDecimal.ZERO) <= 0) {
                throw new AppException(ErrorCode.INVALID_AMOUNT, "Số tiền phân bổ cho từng học sinh phải lớn hơn 0!");
            }
            HocSinh hs = studentMap.get(item.getMaHocSinh());
            if (hs == null) {
                throw new AppException(ErrorCode.HOC_SINH_NOT_FOUND, "Không tìm thấy học sinh với mã: " + item.getMaHocSinh());
            }
            hocSinhList.add(hs);
            tongTien = tongTien.add(item.getSoTien());
        }

        BigDecimal tongTienDaNhan = baiTaiTro.getTongTienDaNhan() != null
                ? baiTaiTro.getTongTienDaNhan()
                : BigDecimal.ZERO;
        BigDecimal daPhanBo = dotPhanBoRepository.sumAllocatedAmountByCampaignExcludingRejected(baiTaiTro.getMaBaiTaiTro());
        if (daPhanBo == null) {
            daPhanBo = BigDecimal.ZERO;
        }
        BigDecimal soDuKhaDung = tongTienDaNhan.subtract(daPhanBo);
        if (daPhanBo.add(tongTien).compareTo(tongTienDaNhan) > 0) {
            throw new AppException(ErrorCode.INVALID_AMOUNT,
                    "Tổng tiền phân bổ mới (" + tongTien + " VNĐ) cộng với số tiền đã phân bổ trước đó (" + daPhanBo
                            + " VNĐ) vượt quá tổng tiền quỹ đã nhận của bài tài trợ (" + tongTienDaNhan
                            + " VNĐ). Số dư khả dụng còn lại: " + soDuKhaDung.max(BigDecimal.ZERO) + " VNĐ!");
        }

        // 1. Tạo đợt phân bổ với trangthai = ChoDuyet
        DotPhanBo dotPhanBo = DotPhanBo.builder()
                .baiTaiTro(baiTaiTro)
                .tenDot(request.getTenDot().trim())
                .tongTien(tongTien)
                .ngayTrao(request.getNgayTrao())
                .trangThai(TrangThaiDotPhanBo.CHODUYET)
                .canBo(canBo)
                .hieuTruong(null)
                .build();

        DotPhanBo savedDot = dotPhanBoRepository.save(dotPhanBo);
        log.info("Đã tạo đợt phân bổ #{} thành công với trạng thái ChoDuyet, tổng tiền: {}",
                savedDot.getMaDotPhanBo(), tongTien);

        // 2. Tạo danh sách chi tiết phân bổ (CT_PHANBO)
        List<CTPhanBo> details = new ArrayList<>();
        for (int i = 0; i < request.getChiTietPhanBo().size(); i++) {
            DistributionDetailItemRequest item = request.getChiTietPhanBo().get(i);
            HocSinh hs = hocSinhList.get(i);

            CTPhanBo ct = CTPhanBo.builder()
                    .dotPhanBo(savedDot)
                    .hocSinh(hs)
                    .soTien(item.getSoTien())
                    .nguoiNhan(item.getNguoiNhan())
                    .ngayNhan(request.getNgayTrao())
                    .ghiChu(item.getGhiChu())
                    .build();
            details.add(ct);
        }

        List<CTPhanBo> savedDetails = ctPhanBoRepository.saveAll(details);
        log.info("Đã lưu {} bản ghi chi tiết phân bổ cho đợt #{}", savedDetails.size(), savedDot.getMaDotPhanBo());

        return mapToDistributionResponse(savedDot, savedDetails);
    }

    /**
     * 4.2 Lấy danh sách toàn bộ các đợt phân bổ
     */
    @Transactional(readOnly = true)
    public List<DistributionResponse> getAllDistributions() {
        List<DotPhanBo> list = dotPhanBoRepository.findAllByOrderByMaDotPhanBoDesc();
        return list.stream()
                .map(dot -> mapToDistributionResponse(dot, null))
                .collect(Collectors.toList());
    }

    /**
     * 4.3 Xem chi tiết một đợt phân bổ kèm danh sách học sinh nhận hỗ trợ
     */
    @Transactional(readOnly = true)
    public DistributionResponse getDistributionDetail(Long maDotPhanBo) {
        DotPhanBo dot = dotPhanBoRepository.findById(maDotPhanBo)
                .orElseThrow(() -> new AppException(ErrorCode.DOT_PHAN_BO_NOT_FOUND));

        List<CTPhanBo> details = ctPhanBoRepository.findByDotPhanBo_MaDotPhanBo(maDotPhanBo);
        return mapToDistributionResponse(dot, details);
    }

    /**
     * 4.4 Cập nhật tiến độ giải ngân: Chuyển trạng thái đợt phân bổ sang Đã trao / Đã giải ngân (DATRAO)
     */
    @Transactional
    public DistributionResponse markAsDisbursed(Long maDotPhanBo, Long canBoId) {
        log.info("Cán bộ #{} cập nhật giải ngân hoàn thành cho đợt phân bổ #{}", canBoId, maDotPhanBo);

        DotPhanBo dot = dotPhanBoRepository.findById(maDotPhanBo)
                .orElseThrow(() -> new AppException(ErrorCode.DOT_PHAN_BO_NOT_FOUND));

        if (dot.getTrangThai() != TrangThaiDotPhanBo.DADUYET) {
            throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Chỉ có thể xác nhận đã giải ngân / đã trao cho đợt phân bổ đã được Ban Giám Hiệu phê duyệt (DADUYET)!");
        }

        dot.setTrangThai(TrangThaiDotPhanBo.DATRAO);
        DotPhanBo saved = dotPhanBoRepository.save(dot);
        List<CTPhanBo> details = ctPhanBoRepository.findByDotPhanBo_MaDotPhanBo(maDotPhanBo);

        log.info("Đợt phân bổ #{} đã chuyển sang trạng thái DATRAO", maDotPhanBo);
        return mapToDistributionResponse(saved, details);
    }

    private DistributionResponse mapToDistributionResponse(DotPhanBo dot, List<CTPhanBo> details) {
        TTTaiTro bai = dot.getBaiTaiTro();
        NguoiDung canBo = dot.getCanBo();
        NguoiDung hieuTruong = dot.getHieuTruong();

        List<DistributionDetailResponse> detailResponses = null;
        if (details != null) {
            detailResponses = details.stream().map(ct -> {
                HocSinh hs = ct.getHocSinh();
                return DistributionDetailResponse.builder()
                        .maChiTietPhanBo(ct.getMaChiTietPhanBo())
                        .maHocSinh(hs != null ? hs.getMaHocSinh() : null)
                        .tenHocSinh(hs != null ? hs.getHoTen() : null)
                        .lop(hs != null ? hs.getLop() : null)
                        .soTien(ct.getSoTien())
                        .nguoiNhan(ct.getNguoiNhan())
                        .ngayNhan(ct.getNgayNhan())
                        .ghiChu(ct.getGhiChu())
                        .build();
            }).collect(Collectors.toList());
        }

        return DistributionResponse.builder()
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
                .maHieuTruong(hieuTruong != null ? hieuTruong.getMaNguoiDung() : null)
                .tenHieuTruong(hieuTruong != null ? hieuTruong.getHoTen() : null)
                .chiTietPhanBo(detailResponses)
                .build();
    }
}
