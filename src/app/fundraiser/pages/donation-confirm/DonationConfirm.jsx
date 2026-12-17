// Trang Xác nhận tiếp nhận kinh phí tài trợ thực tế (Fundraiser)
// Kết nối API Backend: PUT /fundraiser/approvals/donations/{id}/confirm
import { useState, useEffect, useMemo } from 'react';
import {
  getPendingDonations,
  getAllDonations,
  confirmDonation,
  requestDonationSupplement,
} from '../../../../services/donationService';
import { getFundraiserCampaigns, getAllCampaigns } from '../../../../services/campaignService';
import Card from '../../../../components/Card/Card';
import Table from '../../../../components/Table/Table';
import Button from '../../../../components/Button/Button';
import Modal from '../../../../components/Modal/Modal';
import Input from '../../../../components/Input/Input';
import Loading from '../../../../components/Loading/Loading';
import { useNotification } from '../../../../components/Notification/Notification';
import { formatDate, formatCurrency, DEFAULT_FALLBACK_IMAGE } from '../../../../utils/formatters';
import { FiCheckCircle, FiClock, FiDollarSign, FiCheck, FiInfo, FiImage, FiAlertTriangle, FiSearch } from 'react-icons/fi';
import './DonationConfirm.css';

const DonationConfirm = () => {
  const { addToast } = useNotification();
  const [loading, setLoading] = useState(true);
  const [receivedList, setReceivedList] = useState([]);
  const [pendingConfirmList, setPendingConfirmList] = useState([]);
  const [supplementList, setSupplementList] = useState([]);
  const [campaigns, setCampaigns] = useState([]);
  const [filterType, setFilterType] = useState('CHOXACNHAN');

  // Quick Confirm by ID
  const [quickId, setQuickId] = useState('');

  // Modal xác nhận nhận tiền
  const [confirmModalOpen, setConfirmModalOpen] = useState(false);
  const [selectedDonation, setSelectedDonation] = useState(null);
  const [actualAmount, setActualAmount] = useState('');
  const [receiveNote, setReceiveNote] = useState('');
  const [submitting, setSubmitting] = useState(false);

  // Modal yêu cầu bổ sung minh chứng
  const [supplementModalOpen, setSupplementModalOpen] = useState(false);
  const [supplementReason, setSupplementReason] = useState('');

  const fetchList = async () => {
    try {
      setLoading(true);
      const [pendingConfirmRes, supplementRes, statementsRes, campRes] = await Promise.all([
        getPendingDonations('CHOXACNHAN').catch(() => []),
        getPendingDonations('CANBOSUNG').catch(() => []),
        getAllDonations({ size: 100 }).catch(() => ({ data: [] })),
        getFundraiserCampaigns().catch(() => getAllCampaigns({ size: 100 }).then((r) => r.data || [])),
      ]);
      setPendingConfirmList(pendingConfirmRes || []);
      setSupplementList(supplementRes || []);
      setReceivedList(statementsRes?.data || []);
      setCampaigns(Array.isArray(campRes) ? campRes : (campRes?.data || []));
    } catch (err) {
      console.error('Lỗi khi tải danh sách tiếp nhận:', err);
      addToast('Không thể tải danh sách tiếp nhận kinh phí', 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchList();
  }, []);

  const getCampaignTitle = (row) => {
    if (row?.tieuDeBaiTaiTro) return row.tieuDeBaiTaiTro;
    const cId = row?.maBaiTaiTro;
    if (!cId) return 'Chiến dịch gây quỹ';
    const c = campaigns.find((camp) => Number(camp.maBaiTaiTro) === Number(cId));
    return c?.tieuDe || c?.tieude || `Chiến dịch #${cId}`;
  };

  const allDonations = useMemo(() => {
    const map = new Map();
    receivedList.forEach((d) => map.set(Number(d.maTaiTro), d));
    supplementList.forEach((d) => map.set(Number(d.maTaiTro), d));
    pendingConfirmList.forEach((d) => map.set(Number(d.maTaiTro), d));
    return Array.from(map.values());
  }, [receivedList, supplementList, pendingConfirmList]);

  const filteredDonations = useMemo(() => {
    return allDonations.filter((d) => {
      const st = String(d.trangThai || d.trangthai || '').toUpperCase();
      if (filterType === 'ALL') return true;
      if (filterType === 'CHOXACNHAN') return st === 'CHOXACNHAN';
      if (filterType === 'CANBOSUNG') return st === 'CANBOSUNG';
      if (filterType === 'DANHAN') return st === 'DANHAN' || st === 'HOANTHANH';
      return true;
    });
  }, [allDonations, filterType]);

  const handleOpenConfirm = (row) => {
    setSelectedDonation(row);
    // Không tự động điền số tiền dự kiến hay khai báo — cán bộ phải tự đối soát sao kê và nhập
    setActualAmount('');
    setReceiveNote('');
    setConfirmModalOpen(true);
  };

  const handleOpenSupplement = (row) => {
    setSelectedDonation(row);
    setSupplementReason('');
    setSupplementModalOpen(true);
  };

  const handleSupplementSubmit = async () => {
    if (!String(supplementReason || '').trim()) {
      addToast('Vui lòng nhập lý do yêu cầu bổ sung hoặc điều chỉnh minh chứng', 'warning');
      return;
    }
    const id = selectedDonation.maTaiTro || selectedDonation.id;
    try {
      setSubmitting(true);
      await requestDonationSupplement(id, supplementReason);
      addToast(`Đã gửi yêu cầu bổ sung minh chứng cho đơn #${id}`, 'success');
      setSupplementModalOpen(false);
      fetchList();
      window.dispatchEvent(new CustomEvent('sidebar:refresh-badges'));
    } catch (err) {
      addToast(err?.response?.data?.message || err.message || 'Không thể gửi yêu cầu bổ sung', 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleOpenQuickConfirm = () => {
    const idNum = Number(quickId);
    if (!idNum || idNum <= 0) {
      addToast('Vui lòng nhập Mã tài trợ hợp lệ (VD: 6)', 'warning');
      return;
    }
    const existing = allDonations.find((d) => Number(d.maTaiTro) === idNum);
    if (existing) {
      handleOpenConfirm(existing);
    } else {
      setSelectedDonation({
        maTaiTro: idNum,
        tenHienThi: `Đơn tài trợ #${idNum}`,
        soTienDk: 0,
        trangThai: 'CHOXACNHAN',
      });
      setActualAmount('');
      setReceiveNote('');
      setConfirmModalOpen(true);
    }
  };

  const handleConfirmSubmit = async () => {
    if (!actualAmount || Number(actualAmount) < 1000) {
      addToast('Số tiền thực nhận tối thiểu là 1,000 VNĐ', 'warning');
      return;
    }
    if (isDifferentAmount && !String(receiveNote || '').trim()) {
      addToast('Số tiền thực nhận khác số tiền đăng ký, vui lòng nhập lý do/ghi chú đối soát!', 'warning');
      return;
    }

    const id = selectedDonation.maTaiTro || selectedDonation.id;
    try {
      setSubmitting(true);
      const res = await confirmDonation(id, {
        soTienTt: Number(actualAmount),
        ghiChu: receiveNote,
      });

      const confirmedAmt = res?.soTienTt ?? Number(actualAmount);
      const newCampaignTotal = res?.tongTienDaNhanMoi;
      addToast(
        newCampaignTotal !== undefined
          ? `Xác nhận nhận ${formatCurrency(confirmedAmt)} thành công! Tổng quỹ chiến dịch mới: ${formatCurrency(newCampaignTotal)}`
          : `Đã xác nhận tiếp nhận thành công khoản tài trợ #${id} (${formatCurrency(confirmedAmt)})!`,
        'success'
      );
      setConfirmModalOpen(false);
      setQuickId('');
      fetchList();
      window.dispatchEvent(new CustomEvent('sidebar:refresh-badges'));
    } catch (err) {
      const msg = err?.response?.data?.message || err.message || 'Lỗi khi xác nhận tiếp nhận';
      addToast(msg, 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const registeredAmt = Number(selectedDonation?.soTienDk ?? selectedDonation?.soTienDK ?? selectedDonation?.amount ?? 0);
  const actualAmtNum = Number(actualAmount || 0);
  const isDifferentAmount = actualAmtNum > 0 && registeredAmt > 0 && actualAmtNum !== registeredAmt;

  const columns = [
    {
      key: 'maTaiTro',
      title: 'Mã TT',
      width: '90px',
      render: (val, row) => `#TT${val || row.id}`,
    },
    {
      key: 'tenHienThi',
      title: 'Nhà hảo tâm',
      render: (val, row) => (
        <div>
          <div className="font-semibold text-primary">{val || 'Nhà hảo tâm'}</div>
          <div className="text-muted text-sm">{getCampaignTitle(row)}</div>
        </div>
      ),
    },
    {
      key: 'soTienDk',
      title: 'Số tiền đăng ký',
      width: '150px',
      align: 'right',
      render: (val, row) => {
        const reg = val ?? row.soTienDK ?? row.amount;
        return reg ? (
          <span className="font-semibold text-text">{formatCurrency(reg)}</span>
        ) : (
          <span className="text-muted">—</span>
        );
      },
    },
    {
      key: 'soTienTt',
      title: 'Số tiền thực nhận',
      width: '150px',
      align: 'right',
      render: (val, row) => {
        const st = String(row.trangThai || '').toUpperCase();
        if (st === 'DANHAN' && val !== null && val !== undefined) {
          return <span className="font-bold text-success">{formatCurrency(val)}</span>;
        }
        return <span className="text-muted confirm-pending-text">Chờ đối soát</span>;
      },
    },
    {
      key: 'ngayGui',
      title: 'Ngày gửi',
      width: '120px',
      render: (val, row) => formatDate(val || row.ngaygui),
    },
    {
      key: 'trangThai',
      title: 'Tình trạng',
      width: '160px',
      render: (val) => {
        const s = String(val || '').toUpperCase();
        if (s === 'DANHAN' || s === 'HOANTHANH') {
          return (
            <span className="status-tag tag--received">
              <FiCheckCircle /> Đã tiếp nhận
            </span>
          );
        }
        if (s === 'CANBOSUNG') {
          return (
            <span className="status-tag tag--waiting" style={{ color: '#991b1b', background: '#fef2f2' }}>
              <FiAlertTriangle /> Cần bổ sung MC
            </span>
          );
        }
        return (
          <span className="status-tag tag--waiting">
            <FiClock /> Chờ xác nhận MC
          </span>
        );
      },
    },
    {
      key: 'actions',
      title: 'Thao tác',
      width: '260px',
      render: (_, row) => {
        const s = String(row.trangThai || '').toUpperCase();
        if (s === 'CHOXACNHAN') {
          return (
            <div className="table-actions" style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
              <Button
                size="sm"
                variant="primary"
                onClick={() => handleOpenConfirm(row)}
              >
                <FiCheckCircle /> Xác nhận nhận
              </Button>
              <Button
                size="sm"
                variant="outline"
                onClick={() => handleOpenSupplement(row)}
              >
                Yêu cầu bổ sung
              </Button>
            </div>
          );
        }
        if (s === 'CANBOSUNG') {
          return (
            <span className="text-muted text-sm">
              Đã yêu cầu bổ sung: {row.lyDo || 'Chờ NHT cập nhật'}
            </span>
          );
        }
        return (
          <span className="text-muted text-sm font-semibold">
            Đã vào quỹ: {formatDate(row.ngayNhan || row.ngaynhan)}
          </span>
        );
      },
    },
  ];

  const countReceived = allDonations.filter((d) => String(d.trangThai || '').toUpperCase() === 'DANHAN').length;
  const countWaiting = allDonations.filter((d) => String(d.trangThai || '').toUpperCase() === 'CHOXACNHAN').length;
  const countSupplement = allDonations.filter((d) => String(d.trangThai || '').toUpperCase() === 'CANBOSUNG').length;

  return (
    <div className="donation-confirm-page">
      <div className="page-header">
        <div>
          <h1 className="page-title">Minh Chứng Tài Trợ Chờ Xác Nhận</h1>
          <p className="page-subtitle">
            Kiểm tra ảnh biên lai NHT đã gửi, đối chiếu sao kê ngân hàng và nhập chính xác số tiền thực tế đã nhận (CHOXACNHAN → DANHAN).
          </p>
        </div>

        <div className="confirm-filter-tabs">
          <button
            className={`filter-pill ${filterType === 'CHOXACNHAN' ? 'active' : ''}`}
            onClick={() => setFilterType('CHOXACNHAN')}
          >
            Chờ xác nhận minh chứng ({countWaiting})
          </button>
          <button
            className={`filter-pill ${filterType === 'CANBOSUNG' ? 'active' : ''}`}
            onClick={() => setFilterType('CANBOSUNG')}
          >
            Cần bổ sung ({countSupplement})
          </button>
          <button
            className={`filter-pill ${filterType === 'DANHAN' ? 'active' : ''}`}
            onClick={() => setFilterType('DANHAN')}
          >
            Đã tiếp nhận vào quỹ ({countReceived})
          </button>
          <button
            className={`filter-pill ${filterType === 'ALL' ? 'active' : ''}`}
            onClick={() => setFilterType('ALL')}
          >
            Tất cả
          </button>
        </div>
      </div>

      {/* Thẻ thống kê nhanh */}
      <div className="stats-row">
        <Card className="stat-card">
          <div className="stat-icon icon-money">
            <FiDollarSign />
          </div>
          <div className="stat-info">
            <span className="stat-label">Tổng đơn đã tiếp nhận</span>
            <span className="stat-value">{countReceived} đơn</span>
          </div>
        </Card>

        <Card className="stat-card">
          <div className="stat-icon icon-waiting">
            <FiClock />
          </div>
          <div className="stat-info">
            <span className="stat-label">Đang chờ nhận thực tế</span>
            <span className="stat-value text-warning">{countWaiting} đơn</span>
          </div>
        </Card>

        <Card className="stat-card">
          <div className="stat-icon icon-money">
            <FiSearch />
          </div>
          <div className="stat-info stat-info--full">
            <span className="stat-label">Xác nhận nhanh theo Mã TT</span>
            <div className="quick-confirm-row">
              <input
                type="number"
                className="input-field quick-confirm-input"
                placeholder="Mã TT..."
                value={quickId}
                onChange={(e) => setQuickId(e.target.value)}
              />
              <Button size="sm" variant="outline" onClick={handleOpenQuickConfirm}>
                Đối soát
              </Button>
            </div>
          </div>
        </Card>
      </div>

      <Card padding={false}>
        {loading ? (
          <Loading rows={5} type="skeleton" />
        ) : (
          <Table
            columns={columns}
            data={filteredDonations}
            rowKey="maTaiTro"
            emptyTitle="Không có đơn nào cần xử lý"
            emptyDescription={
              filterType === 'DADUYET'
                ? 'Hiện chưa có đơn đã duyệt (DADUYET) nào chờ xác nhận tiền. Bạn có thể duyệt đơn ở mục "Duyệt tài trợ" hoặc nhập Mã TT ở trên.'
                : 'Chưa có dữ liệu tài trợ phù hợp.'
            }
          />
        )}
      </Card>

      {/* Modal Xác nhận tiếp nhận */}
      <Modal
        isOpen={confirmModalOpen}
        onClose={() => setConfirmModalOpen(false)}
        title={`Xác nhận tiếp nhận tài trợ #${selectedDonation?.maTaiTro || selectedDonation?.id}`}
        size="md"
        footer={
          <div className="modal-buttons">
            <Button variant="outline" onClick={() => setConfirmModalOpen(false)}>
              Hủy
            </Button>
            <Button
              variant="primary"
              onClick={handleConfirmSubmit}
              loading={submitting}
            >
              <FiCheckCircle /> Xác nhận vào quỹ
            </Button>
          </div>
        }
      >
        {selectedDonation && (
          <div className="confirm-modal-body">
            <div className="confirm-prompt-box">
              <FiInfo />
              <span>
                Khoản tài trợ của <strong>{selectedDonation.tenHienThi}</strong> sẽ được chuyển sang trạng thái <strong>Đã nhận (DANHAN)</strong> và tự động cộng dồn số tiền thực nhận vào quỹ chiến dịch.
              </span>
            </div>

            {registeredAmt > 0 && (
              <div className="confirm-registered-row">
                <span>Số tiền đăng ký tài trợ:</span>
                <strong>{formatCurrency(registeredAmt)}</strong>
              </div>
            )}

            {isDifferentAmount && (
              <div className="confirm-diff-alert">
                <FiAlertTriangle className="confirm-diff-icon" />
                <span>
                  Số tiền thực nhận (<strong>{formatCurrency(actualAmtNum)}</strong>) khác với số tiền đăng ký (<strong>{formatCurrency(registeredAmt)}</strong>). Hệ thống sẽ ghi nhận đúng số tiền thực nhận và yêu cầu nhập ghi chú đối soát!
                </span>
              </div>
            )}

            {selectedDonation.anhGiaoDich && (
              <div className="confirm-receipt-box">
                <div className="confirm-receipt-title">
                  <FiImage /> Biên lai nhà hảo tâm đính kèm:
                </div>
                <img
                  src={selectedDonation.anhGiaoDich}
                  alt="Biên lai đối soát"
                  className="confirm-receipt-img"
                  onError={(e) => {
                    e.currentTarget.onerror = null;
                    e.currentTarget.src = DEFAULT_FALLBACK_IMAGE;
                  }}
                />
              </div>
            )}

            <div className="input-row">
              <Input
                type="number"
                label="Số tiền thực tế nhà trường đã nhận (VNĐ)"
                placeholder="Nhập số tiền thực tế từ sao kê ngân hàng..."
                value={actualAmount}
                onChange={(e) => setActualAmount(e.target.value)}
                helpText="Bắt buộc tự đối soát sao kê và nhập số tiền thực nhận (tối thiểu 1,000 VNĐ)."
                required
              />
            </div>

            <Input
              type="textarea"
              rows={3}
              label="Ghi chú xác nhận / Mã tham chiếu sao kê"
              value={receiveNote}
              onChange={(e) => setReceiveNote(e.target.value)}
              placeholder="Ví dụ: Mã giao dịch Vietcombank FT234859..."
            />
          </div>
        )}
      </Modal>

      {/* Modal Yêu cầu bổ sung minh chứng */}
      <Modal
        isOpen={supplementModalOpen}
        onClose={() => setSupplementModalOpen(false)}
        title={`Yêu cầu bổ sung minh chứng #${selectedDonation?.maTaiTro || selectedDonation?.id}`}
        size="md"
        footer={
          <div className="modal-buttons">
            <Button variant="outline" onClick={() => setSupplementModalOpen(false)}>
              Hủy
            </Button>
            <Button variant="primary" onClick={handleSupplementSubmit} loading={submitting}>
              Gửi yêu cầu bổ sung
            </Button>
          </div>
        }
      >
        <div className="confirm-modal-body">
          <p className="text-muted text-sm">
            Trạng thái sẽ chuyển sang <strong>Cần bổ sung minh chứng (CANBOSUNG)</strong> để Nhà hảo tâm tải lại ảnh biên lai hoặc điều chỉnh số tiền khai báo.
          </p>
          <Input
            type="textarea"
            rows={3}
            label="Lý do yêu cầu bổ sung / điều chỉnh *"
            placeholder="Ví dụ: Ảnh biên lai bị mờ số tiền, chưa thấy giao dịch khớp trên sao kê..."
            value={supplementReason}
            onChange={(e) => setSupplementReason(e.target.value)}
            required
          />
        </div>
      </Modal>
    </div>
  );
};

export default DonationConfirm;