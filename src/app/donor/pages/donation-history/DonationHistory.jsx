// DonationHistory: Bảng lịch sử các lượt tài trợ trực tiếp và các đề xuất tài trợ của Nhà hảo tâm
// Kết nối trực tiếp API Backend Spring Boot: GET /donor/donations/history
import { useState, useEffect, useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import { FiImage, FiHeart, FiFileText, FiCheckCircle, FiClock, FiXCircle, FiFilter } from 'react-icons/fi';
import Loading from '../../../../components/Loading/Loading';
import EmptyState from '../../../../components/EmptyState/EmptyState';
import Modal from '../../../../components/Modal/Modal';
import Button from '../../../../components/Button/Button';
import Tabs from '../../../../components/Tabs/Tabs';
import { getDonationHistory } from '../../../../services/donationService';
import { formatCurrency } from '../../../../utils/formatCurrency';
import { formatDate } from '../../../../utils/formatDate';
import './DonationHistory.css';

const DonationHistory = () => {
  const navigate = useNavigate();

  const [activeTab, setActiveTab] = useState('direct'); // 'direct' hoặc 'proposals'
  const [historyData, setHistoryData] = useState({
    tongTienDongGopThanhCong: 0,
    danhSachDongGop: [],
    danhSachDeXuat: [],
  });
  const [loading, setLoading] = useState(true);
  const [previewImage, setPreviewImage] = useState(null);

  // Filters cho lượt tài trợ trực tiếp
  const [selectedStatus, setSelectedStatus] = useState('');
  const [searchTerm, setSearchTerm] = useState('');

  const fetchHistory = async () => {
    try {
      setLoading(true);
      const data = await getDonationHistory();
      setHistoryData(data);
    } catch (err) {
      console.error('Lỗi khi tải lịch sử đóng góp:', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchHistory();
  }, []);

  const totalSuccessfulAmount = historyData?.tongTienDongGopThanhCong || 0;
  const directDonations = historyData?.danhSachDongGop || [];
  const proposals = historyData?.danhSachDeXuat || [];

  // Lọc danh sách đóng góp trực tiếp
  const filteredDonations = useMemo(() => {
    return directDonations.filter((d) => {
      if (selectedStatus && String(d.trangThai).toUpperCase() !== selectedStatus.toUpperCase()) {
        return false;
      }
      if (searchTerm) {
        const term = searchTerm.toLowerCase();
        const camp = (d.tieuDeBaiTaiTro || '').toLowerCase();
        const note = (d.ghiChu || '').toLowerCase();
        const donor = (d.tenHienThi || '').toLowerCase();
        if (!camp.includes(term) && !note.includes(term) && !donor.includes(term)) {
          return false;
        }
      }
      return true;
    });
  }, [directDonations, selectedStatus, searchTerm]);

  // Trạng thái badge tài trợ
  const getDonationStatusBadge = (status) => {
    const s = String(status || '').toUpperCase();
    switch (s) {
      case 'DANHAN':
      case 'HOANTHANH':
        return <span className="badge badge--success">Đã tiếp nhận</span>;
      case 'CHOXACNHAN':
        return <span className="badge badge--warning">Chờ xác nhận minh chứng</span>;
      case 'CANBOSUNG':
        return <span className="badge badge--danger">Cần bổ sung minh chứng</span>;
      case 'DADUYET':
      case 'DAPHE_DUYET':
        return <span className="badge badge--primary">Đã duyệt — Chờ thanh toán</span>;
      case 'TUCHOI':
        return <span className="badge badge--danger">Đã từ chối</span>;
      case 'CHODUYET':
      default:
        return <span className="badge badge--warning">Chờ duyệt đăng ký</span>;
    }
  };

  // Trạng thái badge đề xuất
  const getProposalStatusBadge = (status) => {
    const s = String(status || '').toUpperCase();
    switch (s) {
      case 'DAPHE_DUYET':
      case 'DADUYET':
        return <span className="badge badge--success">Đã phê duyệt</span>;
      case 'TUCHOI':
        return <span className="badge badge--danger">Không tiếp nhận</span>;
      case 'CHODUYET':
      default:
        return <span className="badge badge--warning">Chờ ban giám hiệu duyệt</span>;
    }
  };

  const tabsConfig = [
    { value: 'direct', label: `Lượt tài trợ chiến dịch (${directDonations.length})`, icon: <FiHeart /> },
    { value: 'proposals', label: `Đề xuất tài trợ riêng (${proposals.length})`, icon: <FiFileText /> },
  ];

  return (
    <div className="history-page">
      <div className="history-header">
        <h1>Lịch sử tài trợ & đề xuất</h1>
        <p>Tra cứu chi tiết các khoản đóng góp đã thực hiện, trạng thái đối soát từ nhà trường và các đề xuất tài trợ dự án riêng.</p>
      </div>

      {/* KPI Summary Cards */}
      <div className="progress-summary-cards" style={{ marginBottom: '1.5rem' }}>
        <div className="summary-card">
          <span className="summary-card-label">Tổng số tiền đóng góp thành công</span>
          <span className="summary-card-value">{formatCurrency(totalSuccessfulAmount)}</span>
        </div>
        <div className="summary-card">
          <span className="summary-card-label">Tổng lượt tài trợ chiến dịch</span>
          <span className="summary-card-value history-value--secondary">
            {directDonations.length} lượt
          </span>
        </div>
        <div className="summary-card">
          <span className="summary-card-label">Số đề xuất tài trợ dự án</span>
          <span className="summary-card-value history-value--accent">
            {proposals.length} đề xuất
          </span>
        </div>
      </div>

      {/* Tabs */}
      <div className="history-tabs-wrap">
        <Tabs tabs={tabsConfig} active={activeTab} onChange={setActiveTab} />
      </div>

      {/* TAB 1: TÀI TRỢ CHIẾN DỊCH */}
      {activeTab === 'direct' && (
        <>
          {/* Filter bar */}
          <div className="history-filters">
            <div className="history-filter-item history-filter-search">
              <label htmlFor="search-history">Tìm kiếm theo tên chiến dịch hoặc ghi chú</label>
              <input
                id="search-history"
                type="text"
                className="input-field"
                placeholder="Nhập từ khóa tìm kiếm..."
                value={searchTerm}
                onChange={(e) => setSearchTerm(e.target.value)}
              />
            </div>

            <div className="history-filter-item">
              <label htmlFor="filter-history-status">Trạng thái xác nhận</label>
              <select
                id="filter-history-status"
                value={selectedStatus}
                onChange={(e) => setSelectedStatus(e.target.value)}
              >
                <option value="">Tất cả trạng thái</option>
                <option value="CHODUYET">Chờ duyệt đăng ký</option>
                <option value="DADUYET">Đã duyệt — Chờ thanh toán</option>
                <option value="CHOXACNHAN">Chờ xác nhận minh chứng</option>
                <option value="CANBOSUNG">Cần bổ sung minh chứng</option>
                <option value="DANHAN">Đã tiếp nhận</option>
                <option value="TUCHOI">Đã từ chối</option>
              </select>
            </div>

            {(selectedStatus || searchTerm) && (
              <button
                className="btn btn--outline btn--sm history-clear-btn"
                onClick={() => {
                  setSelectedStatus('');
                  setSearchTerm('');
                }}
              >
                Xóa bộ lọc
              </button>
            )}
          </div>

          {/* History Table */}
          <div className="history-table-card">
            {loading ? (
              <div className="history-loading-wrap">
                <Loading type="skeleton" rows={5} />
              </div>
            ) : filteredDonations.length === 0 ? (
              <EmptyState
                icon={<FiHeart size={40} className="history-empty-icon" />}
                title="Chưa tìm thấy lịch sử đóng góp nào"
                description={searchTerm || selectedStatus ? 'Không có khoản đóng góp nào khớp với bộ lọc.' : 'Bạn chưa có lượt đóng góp chiến dịch nào.'}
                actionLabel="Đăng ký tài trợ ngay"
                onAction={() => navigate('/donor/register-sponsor')}
              />
            ) : (
              <div className="statement-table-wrap">
                <table className="statement-table">
                  <thead>
                    <tr>
                      <th className="history-col-stt">STT</th>
                      <th className="history-col-date">Ngày gửi</th>
                      <th>Chương trình tài trợ</th>
                      <th>Tên hiển thị vinh danh</th>
                      <th className="history-col-amount">Số tiền ĐK</th>
                      <th className="history-col-amount">Số tiền TT</th>
                      <th className="history-col-receipt">Biên lai</th>
                      <th className="history-col-status">Trạng thái</th>
                    </tr>
                  </thead>
                  <tbody>
                    {filteredDonations.map((d, idx) => (
                      <tr key={d.maTaiTro}>
                        <td className="history-cell-stt">{idx + 1}</td>
                        <td>{formatDate(d.ngayGui)}</td>
                        <td className="history-cell-campaign">
                          <div>{d.tieuDeBaiTaiTro || `Chiến dịch #${d.maBaiTaiTro || ''}`}</div>
                          {d.ghiChu && (
                            <div className="history-cell-note">
                              Lời nhắn: {d.ghiChu}
                            </div>
                          )}
                          {d.lyDo && (
                            <div className="history-cell-note text-danger">
                              Lý do: {d.lyDo}
                            </div>
                          )}
                        </td>
                        <td>
                          <span className="history-cell-donor">
                            {d.tenHienThi || 'Nhà hảo tâm ẩn danh'}
                          </span>
                        </td>
                        <td className="history-cell-amount-reg">
                          {formatCurrency(d.soTienDk || 0)}
                        </td>
                        <td className="history-cell-amount-actual">
                          {d.soTienTt !== null && d.soTienTt !== undefined && d.soTienTt > 0 ? (
                            formatCurrency(d.soTienTt)
                          ) : (
                            <span className="text-muted history-cell-pending">
                              Chờ đối soát
                            </span>
                          )}
                        </td>
                        <td className="text-center">
                          {d.anhGiaoDich ? (
                            <button
                              type="button"
                              className="btn btn--outline btn--sm history-receipt-btn"
                              onClick={() => setPreviewImage(d.anhGiaoDich)}
                            >
                              <FiImage /> Xem
                            </button>
                          ) : (
                            <span className="text-muted text-xs">—</span>
                          )}
                        </td>
                        <td>
                          <div style={{ display: 'flex', flexDirection: 'column', gap: '0.35rem', alignItems: 'flex-start' }}>
                            {getDonationStatusBadge(d.trangThai)}
                            {(String(d.trangThai).toUpperCase() === 'DADUYET' ||
                              String(d.trangThai).toUpperCase() === 'CANBOSUNG') && (
                              <button
                                type="button"
                                className="btn btn--primary btn--sm"
                                onClick={() => navigate(`/donor/approved-donations/${d.maTaiTro}`)}
                              >
                                {String(d.trangThai).toUpperCase() === 'CANBOSUNG' ? 'Bổ sung minh chứng' : 'Thanh toán & Gửi MC'}
                              </button>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      )}

      {/* TAB 2: ĐỀ XUẤT TÀI TRỢ RIÊNG */}
      {activeTab === 'proposals' && (
        <div className="history-table-card">
          {loading ? (
            <div className="history-loading-wrap">
              <Loading type="skeleton" rows={4} />
            </div>
          ) : proposals.length === 0 ? (
            <EmptyState
              icon={<FiFileText size={40} className="history-empty-icon" />}
              title="Bạn chưa có đề xuất tài trợ nào"
              description="Nếu bạn muốn tài trợ một hạng mục đặc thù cho các em học sinh, hãy gửi đề xuất dự án riêng cho nhà trường."
              actionLabel="Tạo đề xuất mới"
              onAction={() => navigate('/donor/propose-sponsor')}
            />
          ) : (
            <div className="statement-table-wrap">
              <table className="statement-table">
                <thead>
                  <tr>
                    <th className="history-col-stt">STT</th>
                    <th className="history-col-date">Ngày gửi</th>
                    <th>Tiêu đề đề xuất</th>
                    <th>Chương trình gắn kèm</th>
                    <th className="history-col-estimate">Dự toán (VNĐ)</th>
                    <th className="history-col-proposal-status">Trạng thái thẩm định</th>
                  </tr>
                </thead>
                <tbody>
                  {proposals.map((prop, idx) => (
                    <tr key={prop.maDeXuat}>
                      <td className="history-cell-stt">{idx + 1}</td>
                      <td>{formatDate(prop.ngayGui)}</td>
                      <td>
                        <strong className="history-proposal-title">{prop.tieuDe}</strong>
                        {prop.mucDichSd && (
                          <div className="history-proposal-purpose">
                            <strong>Mục đích:</strong> {prop.mucDichSd}
                          </div>
                        )}
                        {prop.lyDoTuChoi && (
                          <div className="history-proposal-reject">
                            <strong>Lý do từ chối:</strong> {prop.lyDoTuChoi}
                          </div>
                        )}
                      </td>
                      <td className="history-proposal-campaign">
                        {prop.tieuDeBaiTaiTro || <span className="history-proposal-general">Đề xuất chung toàn trường</span>}
                      </td>
                      <td className="history-cell-amount-actual">
                        {formatCurrency(prop.soTienDx || 0)}
                      </td>
                      <td>
                        <div>{getProposalStatusBadge(prop.trangThai)}</div>
                        {prop.ngayXuLy && (
                          <div className="history-processed-at">
                            Xử lý: {formatDate(prop.ngayXuLy)}
                          </div>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* Modal xem biên lai giao dịch */}
      {previewImage && (
        <Modal
          isOpen={!!previewImage}
          onClose={() => setPreviewImage(null)}
          title="Ảnh chụp biên lai / Giao dịch chuyển khoản"
          size="md"
          footer={
            <Button variant="outline" onClick={() => setPreviewImage(null)}>
              Đóng
            </Button>
          }
        >
          <div className="history-preview-wrap">
            <img
              src={previewImage}
              alt="Biên lai giao dịch"
              className="history-preview-img"
              onError={(e) => {
                e.target.style.display = 'none';
                e.target.parentNode.innerHTML = `<div style="padding: 2rem; color: #666; font-style: italic;">Đường dẫn biên lai: <code>${previewImage}</code><br/>(Không thể hiển thị hình ảnh trực tiếp)</div>`;
              }}
            />
          </div>
        </Modal>
      )}
    </div>
  );
};

export default DonationHistory;