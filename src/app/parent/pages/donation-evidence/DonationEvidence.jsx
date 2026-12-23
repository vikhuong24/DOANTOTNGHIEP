import { showUnavailableImage } from '../../../../utils/imageFallback';
// Trang Gallery Minh chứng trao tặng cho Phụ huynh
// Kết nối trực tiếp API Backend Spring Boot: GET /parent/students & GET /parent/students/{mahocsinh}/evidences
import { useCallback, useRef, useState, useEffect } from 'react';
import { getParentStudents } from '../../../../services/studentService';
import { getParentEvidences } from '../../../../services/evidenceService';
import Card from '../../../../components/Card/Card';
import Tabs from '../../../../components/Tabs/Tabs';
import Lightbox from '../../../../components/Lightbox/Lightbox';
import Loading from '../../../../components/Loading/Loading';
import EmptyState from '../../../../components/EmptyState/EmptyState';
import { formatDate, DEFAULT_FALLBACK_IMAGE } from '../../../../utils/formatters';
import { FiEye, FiImage, FiFilter, FiCalendar, FiUser, FiFileText } from 'react-icons/fi';
import './DonationEvidence.css';

const DonationEvidence = () => {
  const [loadingStudents, setLoadingStudents] = useState(true);
  const [students, setStudents] = useState([]);
  const [selectedStudentId, setSelectedStudentId] = useState(null);

  const [loadingEvidences, setLoadingEvidences] = useState(false);
  const [evidences, setEvidences] = useState([]);
  const [error, setError] = useState(null);

  const [filterType, setFilterType] = useState('ALL');
  const [lightboxOpen, setLightboxOpen] = useState(false);
  const [activeImageIndex, setActiveImageIndex] = useState(0);

  useEffect(() => {
    const fetchStudents = async () => {
      try {
        setLoadingStudents(true);
        const list = await getParentStudents();
        setStudents(list || []);
        if (list && list.length > 0) {
          setSelectedStudentId(list[0].maHocSinh || list[0].mahocsinh);
        }
      } catch (err) {
        console.error('Lỗi khi tải danh sách học sinh:', err);
        setError(err?.message || 'Không thể tải danh sách học sinh thuộc quyền quản lý.');
      } finally {
        setLoadingStudents(false);
      }
    };
    fetchStudents();
  }, []);

  const latestRequest = useRef(0);
  const fetchEvidences = useCallback(async (studentId) => {
    if (!studentId) return;
    const request = ++latestRequest.current;
    try {
      setLoadingEvidences(true);
      setError(null);
      const list = await getParentEvidences(studentId);
      if (request !== latestRequest.current) return;
      setEvidences(list || []);
    } catch (err) {
      if (request !== latestRequest.current) return;
      console.error('Lỗi khi tải minh chứng:', err);
      setError(err?.message || 'Không thể tải danh sách minh chứng của học sinh.');
      setEvidences([]);
    } finally {
      if (request === latestRequest.current) setLoadingEvidences(false);
    }
  }, []);

  useEffect(() => {
    if (selectedStudentId) {
      fetchEvidences(selectedStudentId);
    }
  }, [selectedStudentId, fetchEvidences]);

  const filteredEvidences = evidences.filter((item) => {
    if (filterType === 'ALL') return true;
    return String(item.loaiTaiLieu || '').toUpperCase() === filterType;
  });

  // Lọc các item là hình ảnh (không phải PDF) cho Lightbox
  const imageItems = filteredEvidences.filter(
    (item) => item.duongDanTep && !item.duongDanTep.toLowerCase().endsWith('.pdf')
  );

  const lightboxImages = imageItems.map((item) => ({
    src: item.duongDanTep,
    alt: item.moTa || item.tenDotPhanBo || 'Minh chứng trao tặng',
  }));

  const handleCardClick = (item) => {
    if (!item.duongDanTep) return;
    if (item.duongDanTep.toLowerCase().endsWith('.pdf')) {
      window.open(item.duongDanTep, '_blank', 'noopener,noreferrer');
      return;
    }
    const imgIdx = imageItems.findIndex((x) => x.maMinhChung === item.maMinhChung);
    setActiveImageIndex(imgIdx >= 0 ? imgIdx : 0);
    setLightboxOpen(true);
  };

  if (loadingStudents) {
    return (
      <div className="donation-evidence-page">
        <Loading fullScreen={false} text="Đang tải thông tin học sinh..." />
      </div>
    );
  }

  if (!students.length) {
    return (
      <div className="donation-evidence-page">
        <EmptyState
          icon={<FiUser size={48} />}
          title="Không tìm thấy học sinh nào"
          description="Tài khoản của bạn hiện chưa được liên kết với học sinh nào tại trường Nguyễn Đình Chiểu."
        />
      </div>
    );
  }

  const studentTabs = students.map((s) => ({
    value: s.maHocSinh || s.mahocsinh,
    label: `${s.hoTen || s.hoten} (${s.lop})`,
    icon: <FiUser />,
  }));

  return (
    <div className="donation-evidence-page">
      <div className="page-header">
        <div>
          <h1 className="page-title">Thư Viện Minh Chứng Trao Tặng</h1>
          <p className="page-subtitle">
            Toàn bộ tư liệu, hình ảnh buổi lễ trao tặng học bổng, hóa đơn và biên bản giao nhận của con em bạn
          </p>
        </div>

        {/* Bộ lọc loại tài liệu minh chứng theo LoaiTaiLieu của Backend */}
        <div className="evidence-filters">
          <div className="filter-label">
            <FiFilter /> Lọc theo loại:
          </div>
          <div className="filter-buttons">
            <button
              className={`filter-btn ${filterType === 'ALL' ? 'active' : ''}`}
              onClick={() => setFilterType('ALL')}
            >
              Tất cả
            </button>
            <button
              className={`filter-btn ${filterType === 'HINHANH' ? 'active' : ''}`}
              onClick={() => setFilterType('HINHANH')}
            >
              Hình ảnh trao quà
            </button>
            <button
              className={`filter-btn ${filterType === 'CHUNGTU' ? 'active' : ''}`}
              onClick={() => setFilterType('CHUNGTU')}
            >
              Chứng từ / Biên bản
            </button>
            <button
              className={`filter-btn ${filterType === 'HOADON' ? 'active' : ''}`}
              onClick={() => setFilterType('HOADON')}
            >
              Hóa đơn
            </button>
          </div>
        </div>
      </div>

      {/* Tabs chọn học sinh nếu có nhiều con */}
      <div className="evidence-tabs-wrap">
        <Tabs
          tabs={studentTabs}
          active={selectedStudentId}
          onChange={(val) => setSelectedStudentId(Number(val))}
        />
      </div>

      {loadingEvidences ? (
        <Loading fullScreen={false} text="Đang tải thư viện minh chứng..." />
      ) : error ? (
        <EmptyState
          icon={<FiImage size={48} />}
          title="Không thể tải minh chứng"
          description={error}
          actionLabel="Thử lại"
          onAction={() => fetchEvidences(selectedStudentId)}
        />
      ) : filteredEvidences.length === 0 ? (
        <EmptyState
          icon={<FiImage size={48} />}
          title="Chưa có minh chứng nào"
          description="Hiện chưa có hình ảnh, hóa đơn hoặc biên bản nào được đăng tải cho học sinh này trong danh mục đã chọn."
        />
      ) : (
        <div className="evidence-gallery-grid">
          {filteredEvidences.map((item, idx) => {
            const isPdf = item.duongDanTep?.toLowerCase().endsWith('.pdf');
            return (
              <Card
                key={item.maMinhChung || idx}
                hoverable
                padding={false}
                className="evidence-card"
                onClick={() => handleCardClick(item)}
              >
                <div className="evidence-card-img-wrap">
                  {isPdf ? (
                    <div className="evidence-pdf-placeholder">
                      <FiFileText size={48} />
                      <span className="evidence-pdf-label">
                        Tài liệu PDF
                      </span>
                    </div>
                  ) : (
                    <img
                      src={
                        item.duongDanTep ||
                        DEFAULT_FALLBACK_IMAGE
                      }
                      alt={item.moTa || 'Minh chứng'}
                      className="evidence-card-img"
                      loading="lazy"
                      onError={showUnavailableImage}
                    />
                  )}
                  <div className="evidence-hover-overlay">
                    <FiEye size={24} />
                    <span>{isPdf ? 'Mở tài liệu' : 'Xem phóng to'}</span>
                  </div>
                </div>

                <div className="evidence-card-body">
                  <div className="evidence-card-meta-row">
                    <span className="badge badge--primary evidence-card-type-badge">
                      {item.loaiTaiLieu || 'HINHANH'}
                    </span>
                    {item.ngayTaiLen && (
                      <span className="evidence-card-date-text">
                        <FiCalendar /> {formatDate(item.ngayTaiLen)}
                      </span>
                    )}
                  </div>

                  <p className="evidence-card-desc evidence-card-desc--bold">
                    {item.moTa || item.tenDotPhanBo || 'Minh chứng trao tặng'}
                  </p>

                  {item.tenDotPhanBo && (
                    <div className="evidence-card-dist">
                      Đợt: {item.tenDotPhanBo}
                    </div>
                  )}
                  {item.nguoiDang && (
                    <div className="evidence-card-author">
                      Đăng bởi: {item.nguoiDang}
                    </div>
                  )}
                </div>
              </Card>
            );
          })}
        </div>
      )}

      {/* Lightbox phóng to ảnh */}
      {lightboxOpen && lightboxImages.length > 0 && (
        <Lightbox
          images={lightboxImages}
          initialIndex={activeImageIndex}
          onClose={() => setLightboxOpen(false)}
        />
      )}
    </div>
  );
};

export default DonationEvidence;