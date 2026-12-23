package com.ndc.gayquy.repository;

import com.ndc.gayquy.entity.CTPhanBo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface CTPhanBoRepository extends JpaRepository<CTPhanBo, Long> {

    List<CTPhanBo> findByDotPhanBo_MaDotPhanBo(Long maDotPhanBo);

    List<CTPhanBo> findByHocSinh_MaHocSinh(Long maHocSinh);

    List<CTPhanBo> findByHocSinh_MaHocSinhOrderByNgayNhanDesc(Long maHocSinh);

    @Query("SELECT COALESCE(SUM(c.soTien), 0) FROM CTPhanBo c " +
           "WHERE c.dotPhanBo.trangThai = com.ndc.gayquy.common.enums.TrangThaiDotPhanBo.DATRAO")
    BigDecimal tinhTongTienGiaiNgan();

    @Query("SELECT YEAR(c.ngayNhan), " +
           "MONTH(c.ngayNhan), " +
           "SUM(c.soTien) " +
           "FROM CTPhanBo c " +
           "WHERE c.dotPhanBo.trangThai = com.ndc.gayquy.common.enums.TrangThaiDotPhanBo.DATRAO " +
           "AND c.ngayNhan IS NOT NULL AND (c.dotPhanBo.ngayTrao IS NULL OR c.ngayNhan <> c.dotPhanBo.ngayTrao) " +
           "GROUP BY YEAR(c.ngayNhan), MONTH(c.ngayNhan) " +
           "ORDER BY YEAR(c.ngayNhan) DESC, MONTH(c.ngayNhan) DESC")
    List<Object[]> thongKeGiaiNganTheoThang();

    @Query("SELECT COUNT(DISTINCT c.hocSinh.maHocSinh) FROM CTPhanBo c " +
           "WHERE c.dotPhanBo.trangThai = com.ndc.gayquy.common.enums.TrangThaiDotPhanBo.DATRAO")
    long countDistinctHocSinhNhanHoTro();

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "hocSinh")
    List<CTPhanBo> findByDotPhanBo_MaDotPhanBoIn(List<Long> ids);

    // Legacy entries copied the planned timestamp verbatim. Keep amounts but flag an uncertain period.
    interface PublicBatch {
        Long getMaDotPhanBo();
        Long getMaBaiTaiTro();
        String getTieuDeBaiTaiTro();
        String getTenDot();
        java.time.LocalDateTime getNgayTrao();
        BigDecimal getTongTien();
        long getSoHocSinhNhan();
    }

    @Query("""
        select d.maDotPhanBo as maDotPhanBo, b.maBaiTaiTro as maBaiTaiTro,
               b.tieuDe as tieuDeBaiTaiTro, d.tenDot as tenDot,
               nullif(c.ngayNhan,d.ngayTrao) as ngayTrao, sum(c.soTien) as tongTien,
               count(distinct c.hocSinh.maHocSinh) as soHocSinhNhan
        from CTPhanBo c join c.dotPhanBo d join d.baiTaiTro b
        where d.trangThai = com.ndc.gayquy.common.enums.TrangThaiDotPhanBo.DATRAO
          and b.trangThai in (com.ndc.gayquy.common.enums.TrangThaiBaiDang.DADUYET,
                              com.ndc.gayquy.common.enums.TrangThaiBaiDang.KETTHUC)
          and (?1 is null or b.maBaiTaiTro = ?1)
          and (?2 is null or nullif(c.ngayNhan,d.ngayTrao) >= ?2)
          and (?3 is null or nullif(c.ngayNhan,d.ngayTrao) < ?3)
        group by d.maDotPhanBo,b.maBaiTaiTro,b.tieuDe,d.tenDot,nullif(c.ngayNhan,d.ngayTrao)
        order by nullif(c.ngayNhan,d.ngayTrao) desc,d.maDotPhanBo desc
        """)
    List<PublicBatch> publicBatches(Long campaign, java.time.LocalDateTime start, java.time.LocalDateTime end);
}
