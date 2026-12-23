package com.ndc.gayquy.repository;

import com.ndc.gayquy.common.enums.TrangThaiDeXuat;
import com.ndc.gayquy.entity.DeXuatTaiTro;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface DeXuatTaiTroRepository extends JpaRepository<DeXuatTaiTro, Long> {

    List<DeXuatTaiTro> findByNguoiDung_MaNguoiDung(Long maNguoiDung);

    @Query("SELECT d FROM DeXuatTaiTro d WHERE d.nguoiDung.maNguoiDung = :userId ORDER BY d.ngayGui DESC")
    List<DeXuatTaiTro> findByNguoiDungIdOrderByNgayGuiDesc(@Param("userId") Long userId);

    List<DeXuatTaiTro> findByTrangThai(TrangThaiDeXuat trangThai);

    List<DeXuatTaiTro> findByTrangThaiInOrderByNgayGuiDesc(Collection<TrangThaiDeXuat> statuses);

    List<DeXuatTaiTro> findByBaiTaiTro_MaBaiTaiTro(Long maBaiTaiTro);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select d from DeXuatTaiTro d where d.maDeXuat = ?1")
    java.util.Optional<DeXuatTaiTro> findByIdForUpdate(Long id);
}
