package com.ndc.gayquy.repository;

import com.ndc.gayquy.common.enums.TrangThaiTaiTro;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.entity.TaiTro;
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
public interface TaiTroRepository extends JpaRepository<TaiTro, Long> {

    List<TaiTro> findByBaiTaiTro_MaBaiTaiTro(Long maBaiTaiTro);

    List<TaiTro> findByNguoiDung_MaNguoiDung(Long maNguoiDung);

    @Query("SELECT t FROM TaiTro t WHERE t.nguoiDung.maNguoiDung = :userId ORDER BY t.ngayGui DESC")
    List<TaiTro> findByNguoiDungIdOrderByNgayGuiDesc(@Param("userId") Long userId);

    List<TaiTro> findByTrangThai(TrangThaiTaiTro trangThai);

    List<TaiTro> findByTrangThaiInOrderByNgayGuiDesc(Collection<TrangThaiTaiTro> statuses);

    List<TaiTro> findByNguoiDung_MaNguoiDungAndTrangThaiInOrderByNgayGuiDesc(Long maNguoiDung, Collection<TrangThaiTaiTro> statuses);

    List<TaiTro> findByBaiTaiTro_MaBaiTaiTroAndTrangThai(Long maBaiTaiTro, TrangThaiTaiTro trangThai);

    @Query("SELECT t FROM TaiTro t WHERE t.trangThai IN (:statuses) " +
           "AND (:maBaiTaiTro IS NULL OR t.baiTaiTro.maBaiTaiTro = :maBaiTaiTro) " +
           "AND (:fromDate IS NULL OR t.ngayNhan >= :fromDate) " +
           "AND (:toDate IS NULL OR t.ngayNhan < :toDate) " +
           "ORDER BY t.ngayNhan DESC, t.maTaiTro DESC")
    Page<TaiTro> findPublicStatements(
            @Param("statuses") Collection<TrangThaiTaiTro> statuses,
            @Param("maBaiTaiTro") Long maBaiTaiTro,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            Pageable pageable);

    @Query("SELECT COALESCE(SUM(t.soTienTt), 0) FROM TaiTro t WHERE t.trangThai IN (:statuses) " +
           "AND (:maBaiTaiTro IS NULL OR t.baiTaiTro.maBaiTaiTro = :maBaiTaiTro) " +
           "AND (:fromDate IS NULL OR t.ngayNhan >= :fromDate) " +
           "AND (:toDate IS NULL OR t.ngayNhan < :toDate)")
    BigDecimal sumPublicStatementsAmount(
            @Param("statuses") Collection<TrangThaiTaiTro> statuses,
            @Param("maBaiTaiTro") Long maBaiTaiTro,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate);

    @Query("SELECT COALESCE(SUM(t.soTienTt), 0) FROM TaiTro t WHERE t.trangThai IN (:statuses)")
    BigDecimal tinhTongTienQuyenGop(@Param("statuses") Collection<TrangThaiTaiTro> statuses);

    @Query("SELECT YEAR(t.ngayNhan), MONTH(t.ngayNhan), SUM(t.soTienTt) " +
           "FROM TaiTro t " +
           "WHERE t.trangThai IN (:statuses) AND t.ngayNhan IS NOT NULL " +
           "GROUP BY YEAR(t.ngayNhan), MONTH(t.ngayNhan) " +
           "ORDER BY YEAR(t.ngayNhan) DESC, MONTH(t.ngayNhan) DESC")
    List<Object[]> thongKeQuyenGopTheoThang(@Param("statuses") Collection<TrangThaiTaiTro> statuses);

    long countByTrangThaiIn(Collection<TrangThaiTaiTro> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TaiTro t WHERE t.maTaiTro = :maTaiTro")
    Optional<TaiTro> findByIdForUpdate(@Param("maTaiTro") Long maTaiTro);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE TaiTro t SET t.trangThai = com.ndc.gayquy.common.enums.TrangThaiTaiTro.DANHAN, " +
           "t.soTienTt = :soTienTt, t.canBo = :canBo, t.ngayNhan = :ngayNhan, t.ghiChu = :ghiChu, t.lyDo = null " +
           "WHERE t.maTaiTro = :maTaiTro AND t.trangThai = com.ndc.gayquy.common.enums.TrangThaiTaiTro.CHOXACNHAN")
    int markAsReceivedIfPendingConfirm(@Param("maTaiTro") Long maTaiTro,
                                       @Param("soTienTt") BigDecimal soTienTt,
                                       @Param("canBo") NguoiDung canBo,
                                       @Param("ngayNhan") LocalDateTime ngayNhan,
                                       @Param("ghiChu") String ghiChu);
}
