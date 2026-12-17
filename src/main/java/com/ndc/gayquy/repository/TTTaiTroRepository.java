package com.ndc.gayquy.repository;

import com.ndc.gayquy.common.enums.TrangThaiBaiDang;
import com.ndc.gayquy.entity.TTTaiTro;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface TTTaiTroRepository extends JpaRepository<TTTaiTro, Long> {

    List<TTTaiTro> findByTrangThai(TrangThaiBaiDang trangThai);

    long countByTrangThai(TrangThaiBaiDang trangThai);

    List<TTTaiTro> findByTrangThaiInOrderByMaBaiTaiTroDesc(Collection<TrangThaiBaiDang> statuses);

    List<TTTaiTro> findByCanBo_MaNguoiDung(Long maCanBo);

    List<TTTaiTro> findByCanBo_MaNguoiDungOrderByMaBaiTaiTroDesc(Long maCanBo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TTTaiTro t WHERE t.maBaiTaiTro = :maBaiTaiTro")
    Optional<TTTaiTro> findByIdForUpdate(@Param("maBaiTaiTro") Long maBaiTaiTro);

    @Query("SELECT t FROM TTTaiTro t WHERE t.trangThai IN (:statuses) AND (:keyword IS NULL OR LOWER(t.tieuDe) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<TTTaiTro> findActiveCampaigns(@Param("statuses") Collection<TrangThaiBaiDang> statuses, @Param("keyword") String keyword, Pageable pageable);

    /**
     * Thống kê số lượng bài đăng gây quỹ được khởi tạo / bắt đầu theo từng tháng.
     */
    @Query("SELECT YEAR(t.ngayBatDau), MONTH(t.ngayBatDau), COUNT(t) " +
           "FROM TTTaiTro t " +
           "WHERE t.ngayBatDau IS NOT NULL " +
           "GROUP BY YEAR(t.ngayBatDau), MONTH(t.ngayBatDau) " +
           "ORDER BY YEAR(t.ngayBatDau) DESC, MONTH(t.ngayBatDau) DESC")
    List<Object[]> thongKeSoBaiDangTheoThang();

    /**
     * Cộng dồn số tiền vào tongtiendanhan của bài tài trợ tương ứng.
     * Sử dụng @Modifying và @Query để cập nhật trực tiếp trong DB đảm bảo tính toàn vẹn dữ liệu.
     */
    @Modifying
    @Query("UPDATE TTTaiTro t SET t.tongTienDaNhan = COALESCE(t.tongTienDaNhan, 0) + :soTien WHERE t.maBaiTaiTro = :maBaiTaiTro")
    int congDonTongTienDaNhan(@Param("maBaiTaiTro") Long maBaiTaiTro, @Param("soTien") BigDecimal soTien);

    /**
     * Tự động chuyển các bài đăng đang hoạt động (DADUYET) sang KETTHUC khi đã quá thời gian kết thúc.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE TTTaiTro t SET t.trangThai = com.ndc.gayquy.common.enums.TrangThaiBaiDang.KETTHUC " +
           "WHERE t.trangThai = com.ndc.gayquy.common.enums.TrangThaiBaiDang.DADUYET " +
           "AND t.ngayKetThuc IS NOT NULL AND t.ngayKetThuc < :now")
    int expireOverdueCampaigns(@Param("now") LocalDateTime now);
}
