package com.ndc.gayquy.repository;

import com.ndc.gayquy.common.enums.TrangThaiDotPhanBo;
import com.ndc.gayquy.entity.DotPhanBo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

@Repository
public interface DotPhanBoRepository extends JpaRepository<DotPhanBo, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DotPhanBo d where d.maDotPhanBo = :id")
    java.util.Optional<DotPhanBo> findByIdForUpdate(@Param("id") Long id);


    List<DotPhanBo> findByBaiTaiTro_MaBaiTaiTro(Long maBaiTaiTro);

    List<DotPhanBo> findByCanBo_MaNguoiDungOrderByMaDotPhanBoDesc(Long maCanBo);

    List<DotPhanBo> findAllByOrderByMaDotPhanBoDesc();

    List<DotPhanBo> findByTrangThai(TrangThaiDotPhanBo trangThai);

    List<DotPhanBo> findByTrangThaiInOrderByMaDotPhanBoDesc(Collection<TrangThaiDotPhanBo> statuses);

    @Query("SELECT COALESCE(SUM(d.tongTien), 0) FROM DotPhanBo d " +
           "WHERE d.baiTaiTro.maBaiTaiTro = :maBaiTaiTro " +
           "AND d.trangThai <> com.ndc.gayquy.common.enums.TrangThaiDotPhanBo.TUCHOI")
    BigDecimal sumAllocatedAmountByCampaignExcludingRejected(@Param("maBaiTaiTro") Long maBaiTaiTro);
}
