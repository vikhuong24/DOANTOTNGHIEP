package com.ndc.gayquy.repository;

import com.ndc.gayquy.entity.HocSinh;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HocSinhRepository extends JpaRepository<HocSinh, Long> {
    List<HocSinh> findByPhuHuynh_MaNguoiDung(Long maPhuHuynh);
    List<HocSinh> findByPhuHuynh_MaNguoiDungOrderByMaHocSinhAsc(Long maPhuHuynh);
    List<HocSinh> findByLop(String lop);

    @Query("SELECT h FROM HocSinh h LEFT JOIN FETCH h.phuHuynh WHERE " +
           "(:keyword IS NULL OR LOWER(h.hoTen) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           " LOWER(h.lop) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           " LOWER(h.loaiHoTro) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "ORDER BY h.maHocSinh ASC")
    List<HocSinh> searchStudents(@Param("keyword") String keyword);
}
