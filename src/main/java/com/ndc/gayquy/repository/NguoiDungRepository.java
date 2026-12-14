package com.ndc.gayquy.repository;

import com.ndc.gayquy.common.enums.TenVaiTro;
import com.ndc.gayquy.entity.NguoiDung;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NguoiDungRepository extends JpaRepository<NguoiDung, Long> {
    Optional<NguoiDung> findByTenDangNhap(String tenDangNhap);
    Optional<NguoiDung> findByEmail(String email);

    @Query("SELECT u FROM NguoiDung u WHERE u.tenDangNhap = :tenDangNhap OR u.email = :email")
    Optional<NguoiDung> findByTenDangNhapOrEmail(@Param("tenDangNhap") String tenDangNhap, @Param("email") String email);

    boolean existsByTenDangNhap(String tenDangNhap);
    boolean existsByEmail(String email);
    boolean existsByTenDangNhapAndMaNguoiDungNot(String tenDangNhap, Long maNguoiDung);
    boolean existsByEmailAndMaNguoiDungNot(String email, Long maNguoiDung);
    List<NguoiDung> findByVaiTro_TenVaiTro(TenVaiTro tenVaiTro);

    @Query("SELECT u FROM NguoiDung u WHERE " +
           "(:maVaiTro IS NULL OR u.vaiTro.maVaiTro = :maVaiTro) AND " +
           "(:keyword IS NULL OR LOWER(u.hoTen) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           " LOWER(u.tenDangNhap) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           " LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           " u.sdt LIKE CONCAT('%', :keyword, '%')) " +
           "ORDER BY u.maNguoiDung DESC")
    List<NguoiDung> searchUsers(@Param("keyword") String keyword, @Param("maVaiTro") Long maVaiTro);

    @Query("SELECT u FROM NguoiDung u WHERE " +
           "(:maVaiTro IS NULL OR u.vaiTro.maVaiTro = :maVaiTro) AND " +
           "(:keyword IS NULL OR LOWER(u.hoTen) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           " LOWER(u.tenDangNhap) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           " LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           " u.sdt LIKE CONCAT('%', :keyword, '%')) " +
           "ORDER BY u.maNguoiDung DESC")
    Page<NguoiDung> searchUsersPage(@Param("keyword") String keyword, @Param("maVaiTro") Long maVaiTro, Pageable pageable);
}
