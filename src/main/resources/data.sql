-- ===================================================================
-- DỮ LIỆU MẪU (5 DÒNG / BẢNG): data.sql
-- Hệ thống gây quỹ trường phổ thông chuyên biệt Nguyễn Đình Chiểu tại Đà Nẵng
-- Dành cho học sinh khiếm thị - Địa danh & con người đặc trưng miền Trung / Đà Nẵng
-- Mật khẩu mặc định của các tài khoản: 123456
-- Chuỗi mã hóa BCrypt của 123456: $2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi
-- ===================================================================

-- 1. BẢNG vaitro (5 dòng)
INSERT INTO vaitro (mavaitro, tenvaitro, mota) VALUES
(1, 'ADMIN', 'Quản trị viên hệ thống toàn quyền'),
(2, 'HIEUTRUONG', 'Hiệu trưởng - Phê duyệt các bài gây quỹ và đợt phân bổ'),
(3, 'CANBO', 'Cán bộ / Giáo viên phụ trách điều phối gây quỹ'),
(4, 'NHATAITRO', 'Nhà hảo tâm, tổ chức đóng góp từ thiện'),
(5, 'PHUHUYNH', 'Phụ huynh hoặc người giám hộ học sinh');

-- 2. BẢNG nguoidung (5 dòng)
-- Đăng nhập bằng tên đăng nhập HOẶC email
INSERT INTO nguoidung (manguoidung, mavaitro, tendangnhap, matkhau, hoten, sdt, email, diachi, trangthai, ngaytao, ngaycapnhat) VALUES
(1, 1, 'admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'Nguyễn Hữu Phước', '0905111222', 'admin@ndc.edu.vn', '120 Lê Duẩn, P. Thạch Thang, Q. Hải Châu, TP. Đà Nẵng', 'HOATDONG', '2026-01-01 08:00:00', '2026-01-01 08:00:00'),
(2, 2, 'hieutruong', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'Thầy Trần Đình Long (Hiệu Trưởng)', '0905333444', 'hieutruong@ndc.edu.vn', '54 Nguyễn Văn Linh, P. Nam Dương, Q. Hải Châu, TP. Đà Nẵng', 'HOATDONG', '2026-01-02 08:00:00', '2026-01-02 08:00:00'),
(3, 3, 'canbo_suong', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'Cô Phan Thị Thu Sương (Cán Bộ)', '0905555666', 'thusuong.phan@ndc.edu.vn', '250 Điện Biên Phủ, P. Chính Gián, Q. Thanh Khê, TP. Đà Nẵng', 'HOATDONG', '2026-01-03 08:00:00', '2026-01-03 08:00:00'),
(4, 4, 'minhtam.tran@gmail.com', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'Ông Huỳnh Bá Tuấn (Nhà Hảo Tâm)', '0905777888', 'minhtam.tran@gmail.com', '85 Ngũ Hành Sơn, P. Mỹ An, Q. Ngũ Hành Sơn, TP. Đà Nẵng', 'HOATDONG', '2026-01-04 08:00:00', '2026-01-04 08:00:00'),
(5, 5, 'phuhuynh_hanh', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'Bà Đặng Thị Mỹ Hạnh (Phụ Huynh)', '0905999000', 'myhanh.ph@gmail.com', 'Thôn Phong Nam, Xã Hòa Châu, Huyện Hòa Vang, TP. Đà Nẵng', 'HOATDONG', '2026-01-05 08:00:00', '2026-01-05 08:00:00');

-- 3. BẢNG hocsinh (5 dòng)
-- Học sinh khiếm thị trường phổ thông chuyên biệt Nguyễn Đình Chiểu Đà Nẵng
INSERT INTO hocsinh (mahocsinh, maphuhuynh, hoten, ngaysinh, gioitinh, lop, loaihotro, mota) VALUES
(1, 5, 'Huỳnh Đặng Minh Khang', '2015-06-18', 'NAM', 'Lớp 3A-KT', 'Khiếm thị hoàn toàn bẩm sinh', 'Học sinh vượt khó học giỏi, thành thạo bảng chữ nổi Braille và tin học âm thanh Jaws'),
(2, 5, 'Trương Thảo My', '2017-10-22', 'NU', 'Lớp 1B-KT', 'Nhìn kém bẩm sinh thị lực dưới 1/10', 'Cần hỗ trợ gậy định hướng và máy phóng to hình ảnh trợ thị điện tử'),
(3, 5, 'Lê Hoàng Nam', '2014-04-12', 'NAM', 'Lớp 5A-KT', 'Khiếm thị & khuyết tật vận động nhẹ', 'Gia cảnh khó khăn tại vùng bão lũ Hòa Vang, cần hỗ trợ bữa ăn bán trú và xe lăn tập đi'),
(4, 5, 'Phan Bảo Ngọc', '2016-12-05', 'NU', 'Lớp 2A-KT', 'Khiếm thị hoàn toàn', 'Có năng khiếu âm nhạc dân tộc xuất sắc, đoạt giải tài năng đàn tranh cấp thành phố'),
(5, 5, 'Đỗ Gia Hưng', '2018-03-15', 'NAM', 'Lớp Mầm-KT', 'Khiếm thị bẩm sinh cả hai mắt', 'Cần can thiệp vận động định hướng không gian và học cụ mầm non chuyên biệt');

-- 4. BẢNG tt_taitro (5 dòng)
-- Các chiến dịch gây quỹ hỗ trợ học sinh khiếm thị
INSERT INTO tt_taitro (mabaitaitro, tieude, noidung, anhbia, muctieu, tongtiendanhan, trangthai, macanbo, mahieutruong, ngaybatdau, ngaykethuc) VALUES
(1, 'Ủng hộ máy đọc sách chữ nổi Braille cho học sinh khiếm thị Đà Nẵng', 'Chiến dịch gây quỹ trang bị 25 thiết bị máy đọc sách chữ nổi Braille điện tử và phần mềm đọc màn hình tiếng Việt phục vụ việc học tập cho học sinh khiếm thị trường Nguyễn Đình Chiểu.', '/uploads/banners/may-doc-sach-braille.jpg', 150000000.00, 95000000.00, 'DADUYET', 3, 2, '2026-01-10 08:00:00', '2026-06-30 23:59:59'),
(2, 'Quyên góp học bổng Ánh Sáng Vượt Khó cho trẻ em mù Đà Nẵng', 'Trao 50 suất học bổng tiếp sức đến trường cho học sinh khiếm thị có hoàn cảnh đặc biệt khó khăn, mồ côi tại khu vực Đà Nẵng và Quảng Nam vượt khó vươn lên.', '/uploads/banners/hoc-bong-anh-sang.jpg', 100000000.00, 100000000.00, 'KETTHUC', 3, 2, '2026-01-15 08:00:00', '2026-04-15 17:00:00'),
(3, 'Tài trợ gậy định hướng thông minh cảm biến vật cản cho học sinh', 'Mua sắm và hướng dẫn sử dụng 80 cây gậy dò đường thông minh có cảm biến siêu âm rung cảnh báo chướng ngại vật giúp học sinh khiếm thị tự tin định hướng di chuyển.', '/uploads/banners/gay-dinh-huong-thong-minh.jpg', 64000000.00, 40000000.00, 'DADUYET', 3, 2, '2026-02-01 08:00:00', '2026-07-31 23:59:59'),
(4, 'Nâng cấp bếp ăn bán trú dinh dưỡng cho học sinh khiếm thị nội trú', 'Cải tạo khu vực bếp ăn, lắp đặt hệ thống máy lọc nước tinh khiết RO và bổ sung suất ăn dinh dưỡng đủ chất cho 120 học sinh khiếm thị ở nội trú tại trường.', '/uploads/banners/bep-an-dinh-duong.jpg', 80000000.00, 25000000.00, 'DADUYET', 3, 2, '2026-02-20 08:00:00', '2026-08-31 23:59:59'),
(5, 'Trang bị phòng âm nhạc và nhạc cụ dân tộc cho trẻ em khiếm thị', 'Trang bị đàn tranh, organ, sáo trúc, trống và bóng chuông rèn luyện thể chất giúp các em học sinh khiếm thị phát huy tối đa năng khiếu cảm thụ nghệ thuật.', '/uploads/banners/nhac-cu-dan-toc.jpg', 50000000.00, 0.00, 'NHAP', 3, 2, '2026-03-01 08:00:00', '2026-09-30 23:59:59');

-- 5. BẢNG taitro (5 dòng)
INSERT INTO taitro (maitaitro, manguoidung, mabaitaitro, tenhienthi, soitendk, soitentt, anhgiaodich, trangthai, macanbo, ghichu, ngaygui, ngaynhan) VALUES
(1, 4, 1, 'Huỳnh Bá Tuấn', 50000000.00, 50000000.00, '/uploads/receipts/bill_dn_01.jpg', 'DANHAN', 3, 'Ủng hộ 10 máy đọc sách chữ nổi Braille cho các cháu', '2026-01-12 09:30:00', '2026-01-12 10:00:00'),
(2, 4, 1, 'Hội Thiện Nguyện Cầu Rồng Đà Nẵng', 45000000.00, 45000000.00, '/uploads/receipts/bill_dn_02.jpg', 'DANHAN', 3, 'Chuyển khoản ủng hộ đợt 1 cho các lớp chữ nổi', '2026-01-20 14:15:00', '2026-01-20 15:00:00'),
(3, NULL, 2, 'Nhà Hảo Tâm Ẩn Danh - Hải Châu', 100000000.00, 100000000.00, '/uploads/receipts/bill_dn_03.jpg', 'DANHAN', 3, 'Tài trợ trọn gói 50 suất học bổng Ánh Sáng Vượt Khó', '2026-01-25 11:00:00', '2026-01-25 11:30:00'),
(4, 4, 3, 'Gia Đình Doanh Nhân Huỳnh Bá Tuấn', 40000000.00, 40000000.00, '/uploads/receipts/bill_dn_04.jpg', 'DANHAN', 3, 'Tài trợ 50 cây gậy định hướng cảm biến thông minh', '2026-02-10 16:45:00', '2026-02-10 17:00:00'),
(5, NULL, 4, 'Công Ty Cổ Phần Công Nghệ Sông Hàn', 25000000.00, 25000000.00, '/uploads/receipts/bill_dn_05.jpg', 'CHODUYET', 3, 'Đang chờ đối soát sao kê ngân hàng Vietcombank Đà Nẵng', '2026-03-01 08:30:00', NULL);

-- 6. BẢNG dexuattaitro (5 dòng)
INSERT INTO dexuattaitro (madexuat, manguoidung, mabaitaitro, tieude, soitendx, mucdichsd, trangthai, macanbo, ngayxuly, lydotuchoi, ngaygui) VALUES
(1, 5, 2, 'Đề xuất xin học bổng Ánh Sáng Vượt Khó cho em Huỳnh Đặng Minh Khang', 3000000.00, 'Gia đình đông con, mẹ làm thuê thời vụ, đề xuất xin học bổng tiếp sức đến trường học kỳ 2', 'DADUYET', 3, '2026-02-05 14:00:00', NULL, '2026-02-01 10:00:00'),
(2, 5, 1, 'Đề xuất mượn và cấp máy đọc sách chữ nổi Braille cho em Trương Thảo My', 6000000.00, 'Thị lực của em suy giảm nhanh, cần chuyển hẳn sang đọc chữ nổi Braille điện tử', 'CHODUYET', 3, NULL, NULL, '2026-02-15 09:20:00'),
(3, 5, 4, 'Đề xuất miễn giảm chi phí bán trú nội trú cho em Lê Hoàng Nam', 2500000.00, 'Gia đình ở vùng xa Hòa Vang chịu ảnh hưởng bão lũ, không đủ khả năng đóng tiền ăn nội trú', 'DADUYET', 3, '2026-02-18 10:30:00', NULL, '2026-02-16 11:00:00'),
(4, 5, 3, 'Đề xuất xin cấp gậy định hướng thông minh cho em Phan Bảo Ngọc', 1200000.00, 'Gậy cũ bị gãy trong lúc tập di chuyển qua các bậc thang trường học', 'DADUYET', 3, '2026-02-25 15:00:00', NULL, '2026-02-22 08:45:00'),
(5, 5, NULL, 'Đề xuất tài trợ chi phí phẫu thuật thẩm mỹ mắt ngoài danh mục', 20000000.00, 'Kinh phí phẫu thuật thẩm mỹ mắt không thuộc phạm vi quỹ can thiệp giáo dục', 'TUCHOI', 3, '2026-03-02 16:00:00', 'Quỹ chỉ hỗ trợ can thiệp giáo dục đặc biệt và thiết bị trợ thị, không hỗ trợ viện phí thẩm mỹ', '2026-02-28 13:10:00');

-- 7. BẢNG dotphanbo (5 dòng)
INSERT INTO dotphanbo (madotphanbo, mabaitaitro, tendot, tongtien, ngaytrao, trangthai, macanbo, mahieutruong) VALUES
(1, 2, 'Đợt 1 - Trao 25 suất học bổng Ánh Sáng học kỳ 1 năm học 2025-2026', 50000000.00, '2026-02-10 09:00:00', 'DATRAO', 3, 2),
(2, 2, 'Đợt 2 - Trao 25 suất học bổng Ánh Sáng còn lại nhân ngày 8/3', 50000000.00, '2026-03-08 09:00:00', 'DATRAO', 3, 2),
(3, 1, 'Đợt 1 - Bàn giao 15 máy đọc sách chữ nổi Braille cho học sinh', 90000000.00, '2026-03-15 14:00:00', 'DADUYET', 3, 2),
(4, 3, 'Đợt 1 - Trao 50 cây gậy định hướng thông minh cho học sinh cấp tiểu học', 40000000.00, '2026-03-25 08:30:00', 'CHODUYET', 3, 2),
(5, 4, 'Đợt 1 - Lắp đặt hệ thống lọc nước RO công nghiệp tại nhà ăn bán trú', 25000000.00, '2026-04-05 08:00:00', 'CHODUYET', 3, 2);

-- 8. BẢNG ct_phanbo (5 dòng)
INSERT INTO ct_phanbo (machitietphanbo, madotphanbo, mahocsinh, sotien, nguoinhan, ngaynhan, ghichu) VALUES
(1, 1, 1, 2000000.00, 'Đặng Thị Mỹ Hạnh (Mẹ nhận thay)', '2026-02-10 09:30:00', 'Học bổng vượt khó học sinh khiếm thị kỳ 1'),
(2, 1, 2, 2000000.00, 'Trương Văn Quang (Bố nhận thay)', '2026-02-10 09:35:00', 'Học bổng vượt khó học sinh khiếm thị kỳ 1'),
(3, 1, 3, 2000000.00, 'Lê Thị Thu (Mẹ nhận thay)', '2026-02-10 09:40:00', 'Trợ cấp bán trú học sinh khiếm thị vượt khó'),
(4, 2, 4, 2000000.00, 'Phan Văn Dũng (Bố nhận thay)', '2026-03-08 09:20:00', 'Học bổng tài năng âm nhạc học sinh khiếm thị'),
(5, 2, 5, 2000000.00, 'Đỗ Văn Cường (Bố nhận thay)', '2026-03-08 09:25:00', 'Học bổng can thiệp sớm cho trẻ khiếm thị mầm non');

-- 9. BẢNG minhchung (5 dòng)
INSERT INTO minhchung (maminhchung, mabaitaitro, madotphanbo, loaitailieu, duongdantep, mota, ngaytailen, manguoidung) VALUES
(1, 2, 1, 'CHUNGTU', '/uploads/proofs/bien_ban_trao_hoc_bong_dn_dot1.pdf', 'Biên bản bàn giao học bổng có chữ ký đại diện phụ huynh và nhà trường', '2026-02-10 11:30:00', 3),
(2, 2, 1, 'HINHANH', '/uploads/proofs/hinh_anh_trao_hoc_bong_san_truong_ndc.jpg', 'Ảnh chụp các em học sinh khiếm thị nhận học bổng tại sân trường Nguyễn Đình Chiểu', '2026-02-10 11:45:00', 3),
(3, 1, 3, 'HOADON', '/uploads/proofs/hoa_don_vat_may_doc_sach_braille.pdf', 'Hóa đơn đỏ VAT nhập khẩu 15 máy đọc sách chữ nổi Braille chuyên dụng', '2026-03-16 10:00:00', 3),
(4, 2, 2, 'CHUNGTU', '/uploads/proofs/danh_sach_ky_nhan_tien_hoc_bong_dot2.pdf', 'Danh sách phụ huynh ký nhận tiền mặt hỗ trợ học sinh khiếm thị đợt 2', '2026-03-08 12:00:00', 3),
(5, 4, NULL, 'CHUNGTU', '/uploads/proofs/hop_dong_cung_cap_nuoc_sach_ro.pdf', 'Hợp đồng kinh tế và phiếu tạm ứng lắp đặt giàn lọc nước RO tại bếp ăn trường', '2026-03-18 15:20:00', 3);

-- 10. BẢNG phanhoi (5 dòng)
INSERT INTO phanhoi (maphanhoi, manguoidung, mabaitaitro, madotphanbo, tieude, noidung, noidungtraloi, macanbo, trangthai, ngaygui, ngaytraloi) VALUES
(1, 4, 1, NULL, 'Tôi muốn tài trợ thêm máy vi tính cài màn hình chữ nổi Braille được không?', 'Kính gửi ban giám hiệu trường Nguyễn Đình Chiểu Đà Nẵng, doanh nghiệp chúng tôi muốn tặng thêm 10 bộ máy vi tính có gắn thiết bị hiển thị nổi chữ Braille thì thủ tục bàn giao thế nào?', 'Dạ kính chào quý nhà tài trợ. Nhà trường vô cùng trân trọng sự đồng hành quý báu này. Kính mời quý vị liên hệ cô Phan Thị Thu Sương (cán bộ quản lý quỹ) qua số 0905555666 để trường đón tiếp và làm thủ tục tiếp nhận hiện vật ạ.', 3, 'DAXULY', '2026-01-15 09:00:00', '2026-01-15 14:30:00'),
(2, 5, 2, 1, 'Thắc mắc thời gian tổ chức trao học bổng đợt 2 cho em Thảo My', 'Cho tôi hỏi đợt 2 trao học bổng sẽ diễn ra ở phòng họp nào của trường để tôi đưa cháu đến?', 'Dạ chào chị Hạnh, lễ trao học bổng đợt 2 sẽ diễn ra tại Hội trường tầng 1, trường THPT Chuyên biệt Nguyễn Đình Chiểu Đà Nẵng lúc 9h00 sáng ngày 08/03/2026 ạ.', 3, 'DAXULY', '2026-02-20 10:00:00', '2026-02-20 16:00:00'),
(3, 4, 3, NULL, 'Tiến độ tập huấn sử dụng gậy định hướng thông minh cho học sinh', 'Tôi muốn biết các cháu học sinh tiểu học đã được hướng dẫn thực hành sử dụng gậy cảm biến an toàn chưa?', 'Dạ kính gửi anh Tuấn, giáo viên chuyên biệt đã hoàn thành tuần tập huấn định hướng không gian cho 50 em và các em đã tự tin di chuyển trong khuôn viên trường ạ.', 3, 'DAXULY', '2026-03-26 08:30:00', '2026-03-26 11:15:00'),
(4, 5, NULL, NULL, 'Hồ sơ xin nhập học lớp 1 khiếm thị cho con tại Đà Nẵng', 'Gia đình tôi ở Quảng Nam có cháu 6 tuổi khiếm thị bẩm sinh, muốn xin vào học nội trú tại trường thì cần giấy chứng nhận khuyết tật và hồ sơ như thế nào?', NULL, NULL, 'CHOXULY', '2026-03-27 14:20:00', NULL),
(5, 4, 4, NULL, 'Đề xuất tài trợ thêm sữa dinh dưỡng và hoa quả tráng miệng bữa trưa cho học sinh', 'Công ty muốn tài trợ định kỳ mỗi tuần 3 bữa sữa tươi tiệt trùng cho toàn bộ 120 học sinh khiếm thị ở nội trú của trường.', NULL, NULL, 'CHOXULY', '2026-03-28 16:00:00', NULL);
