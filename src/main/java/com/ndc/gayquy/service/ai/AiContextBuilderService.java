package com.ndc.gayquy.service.ai;

import com.ndc.gayquy.common.enums.TenVaiTro;
import com.ndc.gayquy.common.enums.TrangThaiPhanHoi;
import com.ndc.gayquy.dto.donor.CampaignProgressResponse;
import com.ndc.gayquy.dto.donor.DonationHistoryResponse;
import com.ndc.gayquy.dto.fundraiser.*;
import com.ndc.gayquy.dto.guest.CampaignSummaryResponse;
import com.ndc.gayquy.dto.guest.PageCustomResponse;
import com.ndc.gayquy.dto.parent.ParentFeedbackResponse;
import com.ndc.gayquy.dto.parent.StudentEvidenceResponse;
import com.ndc.gayquy.dto.parent.StudentResponse;
import com.ndc.gayquy.dto.parent.StudentSupportHistoryResponse;
import com.ndc.gayquy.entity.HocSinh;
import com.ndc.gayquy.repository.HocSinhRepository;
import com.ndc.gayquy.service.donor.DonationService;
import com.ndc.gayquy.service.fundraiser.ApprovalService;
import com.ndc.gayquy.service.fundraiser.DistributionService;
import com.ndc.gayquy.service.fundraiser.EvidenceService;
import com.ndc.gayquy.service.fundraiser.FeedbackService;
import com.ndc.gayquy.service.guest.CampaignService;
import com.ndc.gayquy.service.parent.StudentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Truy xuất dữ liệu nghiệp vụ từ MySQL thông qua các Service hiện có,
 * đảm bảo cô lập dữ liệu nghiêm ngặt theo vai trò và userId đang đăng nhập.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiContextBuilderService {

    private final CampaignService guestCampaignService;
    private final DonationService donorDonationService;
    private final StudentService parentStudentService;
    private final com.ndc.gayquy.service.parent.EvidenceService parentEvidenceService;
    private final com.ndc.gayquy.service.parent.FeedbackService parentFeedbackService;

    private final com.ndc.gayquy.service.fundraiser.CampaignService fundraiserCampaignService;
    private final ApprovalService fundraiserApprovalService;
    private final DistributionService fundraiserDistributionService;
    private final EvidenceService fundraiserEvidenceService;
    private final FeedbackService fundraiserFeedbackService;
    private final HocSinhRepository hocSinhRepository;

    public String buildContext(TenVaiTro role, Long userId) {
        return switch (role) {
            case NHATAITRO -> buildDonorContext(userId);
            case PHUHUYNH -> buildParentContext(userId);
            case CANBO -> buildFundraiserContext(userId);
            default -> throw new IllegalArgumentException("Vai trò không được phép truy xuất ngữ cảnh AI: " + role);
        };
    }

    private String buildDonorContext(Long userId) {
        StringBuilder sb = new StringBuilder();
        appendCommonPublicContext(sb);

        try {
            DonationHistoryResponse history = donorDonationService.getDonationHistory(userId);
            sb.append("\n[LỊCH SỬ TÀI TRỢ CÁ NHÂN CỦA BẠN]\n");
            sb.append("- Tổng tiền đóng góp thành công: ").append(formatMoney(history.getTongTienDongGopThanhCong())).append("\n");

            List<DonationHistoryResponse.TaiTroHistoryItem> donations = history.getDanhSachDongGop();
            if (donations == null || donations.isEmpty()) {
                sb.append("- Chưa có lượt đăng ký tài trợ nào.\n");
            } else {
                sb.append("- Các lượt tài trợ gần nhất:\n");
                donations.stream().limit(8).forEach(d -> sb.append(String.format(
                        "  * Mã #%d | Chiến dịch: %s | Đăng ký: %s | Thực nhận: %s | Trạng thái: %s | Ngày gửi: %s\n",
                        d.getMaTaiTro(), safe(d.getTieuDeBaiTaiTro()),
                        formatMoney(d.getSoTienDk()), formatMoney(d.getSoTienTt()),
                        d.getTrangThai(), d.getNgayGui())));
            }

            List<DonationHistoryResponse.DeXuatHistoryItem> proposals = history.getDanhSachDeXuat();
            if (proposals != null && !proposals.isEmpty()) {
                sb.append("- Các đề xuất tài trợ của bạn:\n");
                proposals.stream().limit(5).forEach(p -> sb.append(String.format(
                        "  * Mã đề xuất #%d | Tiêu đề: %s | Số tiền ĐX: %s | Trạng thái: %s | Lý do từ chối: %s\n",
                        p.getMaDeXuat(), safe(p.getTieuDe()), formatMoney(p.getSoTienDx()),
                        p.getTrangThai(), safe(p.getLyDoTuChoi()))));
            }
        } catch (Exception ex) {
            log.warn("Không thể tải lịch sử tài trợ cho user #{}: {}", userId, ex.getMessage());
        }

        try {
            List<CampaignProgressResponse> progressList = donorDonationService.getCampaignsProgress(userId);
            if (progressList != null && !progressList.isEmpty()) {
                sb.append("\n[TIẾN ĐỘ & MINH CHỨNG CÁC CHIẾN DỊCH BẠN ĐÃ ỦNG HỘ]\n");
                progressList.stream().limit(6).forEach(cp -> {
                    int proofCount = cp.getDanhSachMinhChung() != null ? cp.getDanhSachMinhChung().size() : 0;
                    sb.append(String.format(
                            "  * Chiến dịch #%d (%s): Đã nhận %s / %s (%.1f%%) | Trạng thái: %s | Số minh chứng: %d\n",
                            cp.getMaBaiTaiTro(), safe(cp.getTieuDe()),
                            formatMoney(cp.getTongTienDaNhan()), formatMoney(cp.getMucTieu()),
                            cp.getPhanTramHoanThanh() != null ? cp.getPhanTramHoanThanh() : 0.0,
                            cp.getTrangThai(), proofCount));
                });
            }
        } catch (Exception ex) {
            log.warn("Không thể tải tiến độ chiến dịch cho user #{}: {}", userId, ex.getMessage());
        }

        return sb.toString();
    }

    private String buildParentContext(Long userId) {
        StringBuilder sb = new StringBuilder();
        appendCommonPublicContext(sb);

        try {
            List<StudentResponse> students = parentStudentService.getMyStudents(userId);
            sb.append("\n[DANH SÁCH HỌC SINH THUỘC QUYỀN GIÁM HỘ CỦA BẠN]\n");
            if (students == null || students.isEmpty()) {
                sb.append("- Hiện chưa có hồ sơ học sinh nào được liên kết với tài khoản phụ huynh của bạn.\n");
            } else {
                for (StudentResponse st : students) {
                    sb.append(String.format("- Học sinh #%d: %s | Lớp: %s | Hỗ trợ: %s | Mô tả: %s\n",
                            st.getMaHocSinh(), safe(st.getHoTen()), safe(st.getLop()),
                            safe(st.getLoaiHoTro()), safe(st.getMoTa())));

                    List<StudentSupportHistoryResponse> histories = parentStudentService.getStudentHistory(userId, st.getMaHocSinh());
                    if (histories != null && !histories.isEmpty()) {
                        sb.append("  + Lịch sử nhận hỗ trợ:\n");
                        histories.stream().limit(6).forEach(h -> sb.append(String.format(
                                "    * Đợt: %s (Chiến dịch: %s) | Số tiền: %s | Người nhận: %s | Trạng thái: %s | Ngày nhận: %s\n",
                                safe(h.getTenDotPhanBo()), safe(h.getTieuDeBaiTaiTro()),
                                formatMoney(h.getSoTien()), safe(h.getNguoiNhan()),
                                h.getTrangThaiDotPhanBo(), h.getNgayNhan())));
                    } else {
                        sb.append("  + Chưa ghi nhận đợt phân bổ hỗ trợ nào.\n");
                    }

                    List<StudentEvidenceResponse> evidences = parentEvidenceService.getStudentEvidences(userId, st.getMaHocSinh());
                    if (evidences != null && !evidences.isEmpty()) {
                        sb.append("  + Minh chứng trao tặng liên quan (").append(evidences.size()).append(" tài liệu):\n");
                        evidences.stream().limit(5).forEach(ev -> sb.append(String.format(
                                "    * [%s] Đợt: %s | Mô tả: %s | Ngày tải: %s\n",
                                ev.getLoaiTaiLieu(), safe(ev.getTenDotPhanBo()),
                                safe(ev.getMoTa()), ev.getNgayTaiLen())));
                    }
                }
            }
        } catch (Exception ex) {
            log.warn("Không thể tải dữ liệu học sinh cho phụ huynh #{}: {}", userId, ex.getMessage());
        }

        try {
            List<ParentFeedbackResponse> feedbacks = parentFeedbackService.getMyFeedbacks(userId);
            sb.append("\n[PHẢN HỒI BẠN ĐÃ GỬI]\n");
            if (feedbacks == null || feedbacks.isEmpty()) {
                sb.append("- Bạn chưa gửi phản hồi nào.\n");
            } else {
                feedbacks.stream().limit(5).forEach(fb -> sb.append(String.format(
                        "  * Mã #%d | Tiêu đề: %s | Trạng thái: %s | Trả lời: %s\n",
                        fb.getMaPhanHoi(), safe(fb.getTieuDe()), fb.getTrangThai(), safe(fb.getNoiDungTraLoi()))));
            }
        } catch (Exception ex) {
            log.warn("Không thể tải phản hồi cho phụ huynh #{}: {}", userId, ex.getMessage());
        }

        return sb.toString();
    }

    private String buildFundraiserContext(Long userId) {
        StringBuilder sb = new StringBuilder();
        appendCommonPublicContext(sb);

        try {
            List<CampaignDetailResponse> myCampaigns = fundraiserCampaignService.getMyCampaigns(userId);
            sb.append("\n[BÀI ĐĂNG GÂY QUỸ DO BẠN QUẢN LÝ (").append(myCampaigns.size()).append(" bài)]\n");
            myCampaigns.stream().limit(6).forEach(c -> sb.append(String.format(
                    "  * #%d: %s | Trạng thái: %s | Đã nhận: %s / %s\n",
                    c.getMaBaiTaiTro(), safe(c.getTieuDe()), c.getTrangThai(),
                    formatMoney(c.getTongTienDaNhan()), formatMoney(c.getMucTieu()))));
        } catch (Exception ex) {
            log.warn("Không thể tải bài đăng của cán bộ #{}: {}", userId, ex.getMessage());
        }

        try {
            List<PendingProposalResponse> proposals = fundraiserApprovalService.getPendingProposals();
            List<PendingDonationResponse> donations = fundraiserApprovalService.getPendingDonations();
            sb.append("\n[CÔNG VIỆC CHỜ XỬ LÝ]\n");
            sb.append("- Đề xuất tài trợ chờ duyệt: ").append(proposals.size()).append("\n");
            proposals.stream().limit(5).forEach(p -> sb.append(String.format(
                    "  * ĐX #%d: %s | Số tiền: %s\n", p.getMaDeXuat(), safe(p.getTieuDe()), formatMoney(p.getSoTienDx()))));
            sb.append("- Đăng ký tài trợ chờ duyệt/đối soát: ").append(donations.size()).append("\n");
            donations.stream().limit(5).forEach(d -> sb.append(String.format(
                    "  * TT #%d | Chiến dịch: %s | Số tiền ĐK: %s | Trạng thái: %s\n",
                    d.getMaTaiTro(), safe(d.getTieuDeBaiTaiTro()), formatMoney(d.getSoTienDk()), d.getTrangThai())));
        } catch (Exception ex) {
            log.warn("Không thể tải danh sách chờ duyệt cho cán bộ #{}: {}", userId, ex.getMessage());
        }

        try {
            List<DistributionResponse> distributions = fundraiserDistributionService.getAllDistributions();
            sb.append("\n[ĐỢT PHÂN BỔ KINH PHÍ (").append(distributions.size()).append(" đợt)]\n");
            distributions.stream().limit(5).forEach(dist -> sb.append(String.format(
                    "  * Đợt #%d: %s | Chiến dịch: %s | Tổng tiền: %s | Trạng thái: %s\n",
                    dist.getMaDotPhanBo(), safe(dist.getTenDot()), safe(dist.getTieuDeBaiTaiTro()),
                    formatMoney(dist.getTongTien()), dist.getTrangThai())));
        } catch (Exception ex) {
            log.warn("Không thể tải đợt phân bổ cho cán bộ: {}", ex.getMessage());
        }

        try {
            List<FundraiserEvidenceResponse> evidences = fundraiserEvidenceService.getEvidences(null, null);
            sb.append("\n[MINH CHỨNG]: Tổng số ").append(evidences.size()).append(" tài liệu minh chứng đã tải lên.\n");
        } catch (Exception ex) {
            log.warn("Không thể tải minh chứng cho cán bộ: {}", ex.getMessage());
        }

        try {
            List<FundraiserFeedbackResponse> feedbacks = fundraiserFeedbackService.getFeedbacks(null);
            long pendingCount = feedbacks.stream().filter(f -> f.getTrangThai() == TrangThaiPhanHoi.CHOXULY).count();
            sb.append("\n[PHẢN HỒI]: Tổng ").append(feedbacks.size())
                    .append(" phản hồi (Chờ xử lý: ").append(pendingCount).append(").\n");
            feedbacks.stream().filter(f -> f.getTrangThai() == TrangThaiPhanHoi.CHOXULY).limit(4)
                    .forEach(f -> sb.append(String.format("  * PH #%d: %s | Ngày gửi: %s\n",
                            f.getMaPhanHoi(), safe(f.getTieuDe()), f.getNgayGui())));
        } catch (Exception ex) {
            log.warn("Không thể tải phản hồi cho cán bộ: {}", ex.getMessage());
        }

        return sb.toString();
    }

    private void appendCommonPublicContext(StringBuilder sb) {
        appendPublicSchoolOverview(sb);
        appendPublicCampaigns(sb);
    }

    private void appendPublicSchoolOverview(StringBuilder sb) {
        sb.append("[THÔNG TIN CHUNG & THỐNG KÊ CÔNG KHAI CỦA NHÀ TRƯỜNG]\n");
        sb.append("- Đơn vị: Trường Phổ thông Chuyên biệt Nguyễn Đình Chiểu (TP. Đà Nẵng) — chuyên nuôi dạy, giáo dục và hỗ trợ hòa nhập cho học sinh khiếm thị và đa tật.\n");
        try {
            List<HocSinh> allStudents = hocSinhRepository.findAll();
            long totalStudents = allStudents.size();
            long distinctClasses = allStudents.stream()
                    .map(HocSinh::getLop)
                    .filter(l -> l != null && !l.isBlank())
                    .map(String::trim)
                    .distinct()
                    .count();
            sb.append(String.format("- Tổng số học sinh hiện đang học tập và được quản lý trên hệ thống: %d em", totalStudents));
            if (distinctClasses > 0) {
                sb.append(String.format(" (thuộc %d lớp)", distinctClasses));
            }
            sb.append(".\n");

            Map<String, Long> supportCounts = allStudents.stream()
                    .filter(s -> s.getLoaiHoTro() != null && !s.getLoaiHoTro().isBlank())
                    .collect(Collectors.groupingBy(s -> s.getLoaiHoTro().trim(), Collectors.counting()));
            if (!supportCounts.isEmpty()) {
                String breakdown = supportCounts.entrySet().stream()
                        .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                        .limit(6)
                        .map(e -> e.getKey() + ": " + e.getValue() + " em")
                        .collect(Collectors.joining("; "));
                sb.append("- Thống kê tổng hợp theo nhóm hỗ trợ: ").append(breakdown).append(".\n");
            }
        } catch (Exception ex) {
            log.warn("Không thể tải thống kê học sinh công khai: {}", ex.getMessage());
        }
        sb.append("\n");
    }

    private void appendPublicCampaigns(StringBuilder sb) {
        try {
            PageCustomResponse<CampaignSummaryResponse> page = guestCampaignService.layDanhSachBaiDang(null, 0, 8);
            sb.append("[CÁC CHIẾN DỊCH GÂY QUỸ CÔNG KHAI]\n");
            if (page == null || page.getItems() == null || page.getItems().isEmpty()) {
                sb.append("- Hiện chưa có chiến dịch công khai nào.\n");
            } else {
                for (CampaignSummaryResponse c : page.getItems()) {
                    sb.append(String.format(
                            "- #%d: %s | Trạng thái: %s | Đã nhận: %s / %s (%.1f%%) | Kết thúc: %s\n",
                            c.getMaBaiTaiTro(), safe(c.getTieuDe()), c.getTrangThai(),
                            formatMoney(c.getTongTienDaNhan()), formatMoney(c.getMucTieu()),
                            c.getPhanTramHoanThanh() != null ? c.getPhanTramHoanThanh() : 0.0,
                            c.getNgayKetThuc()));
                }
            }
        } catch (Exception ex) {
            log.warn("Không thể tải danh sách chiến dịch công khai: {}", ex.getMessage());
        }
    }

    private String formatMoney(java.math.BigDecimal amount) {
        if (amount == null) return "0 VNĐ";
        NumberFormat nf = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"));
        return nf.format(amount) + " VNĐ";
    }

    private String safe(String text) {
        return text == null || text.isBlank() ? "(Không có)" : text.trim();
    }
}
