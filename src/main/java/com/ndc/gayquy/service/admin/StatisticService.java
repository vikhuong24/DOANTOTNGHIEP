package com.ndc.gayquy.service.admin;

import com.ndc.gayquy.common.enums.TrangThaiBaiDang;
import com.ndc.gayquy.dto.admin.CampaignStatisticResponse;
import com.ndc.gayquy.dto.admin.MonthlyCampaignStatisticResponse;
import com.ndc.gayquy.repository.TTTaiTroRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service("adminStatisticService")
@RequiredArgsConstructor
public class StatisticService {

    private final TTTaiTroRepository ttTaiTroRepository;

    /**
     * 3. Thống kê bài đăng gây quỹ:
     * - Tổng số bài đăng
     * - Số bài đang chạy (DADUYET)
     * - Số bài theo các trạng thái khác (CHODUYET, KETTHUC, NHAP, TUCHOI)
     * - Biểu đồ thống kê số lượng bài đăng theo từng tháng (sử dụng GROUP BY)
     */
    @Transactional(readOnly = true)
    public CampaignStatisticResponse getCampaignStatistics() {
        log.info("Admin xem thống kê tổng thể các bài đăng gây quỹ");

        long tongSoBaiDang = ttTaiTroRepository.count();
        long soBaiDangChay = ttTaiTroRepository.countByTrangThai(TrangThaiBaiDang.DADUYET);
        long soBaiChoDuyet = ttTaiTroRepository.countByTrangThai(TrangThaiBaiDang.CHODUYET);
        long soBaiKetThuc = ttTaiTroRepository.countByTrangThai(TrangThaiBaiDang.KETTHUC);
        long soBaiNhap = ttTaiTroRepository.countByTrangThai(TrangThaiBaiDang.NHAP);
        long soBaiTuChoi = ttTaiTroRepository.countByTrangThai(TrangThaiBaiDang.TUCHOI);

        List<Object[]> monthlyRaw = ttTaiTroRepository.thongKeSoBaiDangTheoThang();
        List<MonthlyCampaignStatisticResponse> thongKeTheoThang = new ArrayList<>();

        if (monthlyRaw != null) {
            for (Object[] row : monthlyRaw) {
                if (row != null && row.length >= 3 && row[0] != null && row[1] != null && row[2] != null) {
                    Integer nam = ((Number) row[0]).intValue();
                    Integer thang = ((Number) row[1]).intValue();
                    Long soBai = ((Number) row[2]).longValue();

                    thongKeTheoThang.add(MonthlyCampaignStatisticResponse.builder()
                            .nam(nam)
                            .thang(thang)
                            .soBaiDang(soBai)
                            .build());
                }
            }
        }

        return CampaignStatisticResponse.builder()
                .tongSoBaiDang(tongSoBaiDang)
                .soBaiDangChay(soBaiDangChay)
                .soBaiChoDuyet(soBaiChoDuyet)
                .soBaiKetThuc(soBaiKetThuc)
                .soBaiNhap(soBaiNhap)
                .soBaiTuChoi(soBaiTuChoi)
                .thongKeTheoThang(thongKeTheoThang)
                .build();
    }
}
