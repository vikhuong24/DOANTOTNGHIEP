package com.ndc.gayquy.controller.guest;

import com.ndc.gayquy.common.response.ApiResponse;
import com.ndc.gayquy.repository.CTPhanBoRepository;
import com.ndc.gayquy.repository.CTPhanBoRepository.PublicBatch;
import com.ndc.gayquy.repository.MinhChungRepository;
import com.ndc.gayquy.service.guest.StatementService;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@io.swagger.v3.oas.annotations.tags.Tag(name = "Guest")
@RestController
@RequiredArgsConstructor
public class PublicDistributionController {
    private final CTPhanBoRepository batches;
    private final MinhChungRepository evidence;

    @io.swagger.v3.oas.annotations.Operation(summary = "Sao kê công khai các khoản đã trao")
    @GetMapping("/guest/distributions")
    @Transactional(readOnly = true)
    public ApiResponse<Map<String,Object>> list(
            @RequestParam(required = false) Long maBaiTaiTro,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        StatementService.validateFilters(page, size, fromDate, toDate);
        var all = batches.publicBatches(maBaiTaiTro, fromDate == null ? null : fromDate.atStartOfDay(),
                toDate == null ? null : toDate.plusDays(1).atStartOfDay());
        var slice = all.stream().skip((long) page * size).limit(size).toList();
        var files = evidence.findByDotPhanBo_MaDotPhanBoIn(slice.stream().map(PublicBatch::getMaDotPhanBo).toList())
                .stream().collect(Collectors.groupingBy(m -> m.getDotPhanBo().getMaDotPhanBo(),
                        Collectors.mapping(m -> Map.of("maMinhChung", m.getMaMinhChung(),
                                "duongDanTep", m.getDuongDanTep(), "loaiTaiLieu", m.getLoaiTaiLieu(),
                                "moTa", Objects.toString(m.getMoTa(), "")), Collectors.toList())));
        var items = slice.stream().map(b -> {
            Map<String,Object> row = new LinkedHashMap<>();
            row.put("maDotPhanBo", b.getMaDotPhanBo());
            row.put("maBaiTaiTro", b.getMaBaiTaiTro());
            row.put("tieuDeBaiTaiTro", b.getTieuDeBaiTaiTro());
            row.put("tenDot", b.getTenDot());
            row.put("ngayTrao", b.getNgayTrao());
            row.put("tongTien", b.getTongTien());
            row.put("soHocSinhNhan", b.getSoHocSinhNhan());
            row.put("trangThai", "DATRAO");
            row.put("danhSachMinhChung", files.getOrDefault(b.getMaDotPhanBo(), List.of()));
            return row;
        }).toList();
        return ApiResponse.success(Map.of("items", items, "totalElements", all.size(),
                "currentPage", page, "totalPages", (all.size() + size - 1) / size,
                "totalAmount", all.stream().map(PublicBatch::getTongTien).reduce(BigDecimal.ZERO, BigDecimal::add)));
    }
}
