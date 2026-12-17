// ApprovedDonations: Khu vực "Tài trợ đã được duyệt" của Nhà hảo tâm
import { useState, useEffect, useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  FiCheckCircle,
  FiClock,
  FiAlertCircle,
  FiArrowRight,
  FiHeart,
  FiCreditCard,
} from 'react-icons/fi';
import Loading from '../../../../components/Loading/Loading';
import EmptyState from '../../../../components/EmptyState/EmptyState';
import Button from '../../../../components/Button/Button';
import Tabs from '../../../../components/Tabs/Tabs';
import { getApprovedDonations } from '../../../../services/donationService';
import { formatCurrency } from '../../../../utils/formatCurrency';
import { formatDate } from '../../../../utils/formatDate';
import './ApprovedDonations.css';

const TABS = [
  { value: 'ACTION_NEEDED', label: 'Chờ chuyển khoản / Bổ sung' },
  { value: 'CHOXACNHAN', label: 'Chờ cán bộ xác nhận' },
  { value: 'DANHAN', label: 'Đã tiếp nhận' },
  { value: 'ALL', label: 'Tất cả' },
];

const ApprovedDonations = () => {
  const navigate = useNavigate();
  const [loading, setLoading] = useState(true);
  const [donations, setDonations] = useState([]);
  const [activeTab, setActiveTab] = useState('ACTION_NEEDED');

  const fetchApproved = async () => {
    try {
      setLoading(true);
      const list = await getApprovedDonations();
      setDonations(Array.isArray(list) ? list : []);
    } catch (err) {
      console.error('Lỗi tải danh sách tài trợ đã được duyệt:', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchApproved();
  }, []);

  const filtered = useMemo(() => {
    return donations.filter((d) => {
      const st = String(d.trangThai || '').toUpperCase();
      if (activeTab === 'ALL') return true;
      if (activeTab === 'ACTION_NEEDED') return st === 'DADUYET' || st === 'CANBOSUNG';
      return st === activeTab;
    });
  }, [donations, activeTab]);

  const getStatusBadge = (status) => {
    const st = String(status || '').toUpperCase();
    switch (st) {
      case 'DADUYET':
        return <span className="badge badge--primary"><FiCreditCard /> Đã duyệt — Chờ thanh toán</span>;
      case 'CANBOSUNG':
        return <span className="badge badge--danger"><FiAlertCircle /> Cần bổ sung minh chứng</span>;
      case 'CHOXACNHAN':
        return <span className="badge badge--warning"><FiClock /> Chờ xác nhận minh chứng</span>;
      case 'DANHAN':
        return <span className="badge badge--success"><FiCheckCircle /> Đã tiếp nhận</span>;
      default:
        return <span className="badge badge--secondary">{st}</span>;
    }
  };

  if (loading) {
    return (
      <div className="approved-donations-page">
        <Loading text="Đang tải danh sách tài trợ đã được duyệt..." />
      </div>
    );
  }

  return (
    <div className="approved-donations-page">
      <div className="approved-header">
        <div>
          <h1>Tài trợ đã được duyệt</h1>
          <p>
            Danh sách các đăng ký tài trợ đã được cán bộ phê duyệt. Chọn từng khoản để xem thông tin chuyển khoản của nhà trường và tải lên minh chứng thanh toán.
          </p>
        </div>
        <Button variant="outline" onClick={() => navigate('/donor/register-sponsor')}>
          <FiHeart /> Đăng ký tài trợ mới
        </Button>
      </div>

      <Tabs
        tabs={TABS.map((t) => ({
          ...t,
          count: donations.filter((d) => {
            const st = String(d.trangThai || '').toUpperCase();
            if (t.value === 'ALL') return true;
            if (t.value === 'ACTION_NEEDED') return st === 'DADUYET' || st === 'CANBOSUNG';
            return st === t.value;
          }).length,
        }))}
        activeTab={activeTab}
        onChange={setActiveTab}
      />

      {filtered.length === 0 ? (
        <EmptyState
          title="Chưa có đăng ký tài trợ nào trong mục này"
          description="Khi cán bộ phê duyệt đăng ký tài trợ của bạn, khoản tài trợ sẽ xuất hiện tại đây để bạn thực hiện chuyển khoản và gửi minh chứng."
          actionLabel="Đăng ký tài trợ ngay"
          onAction={() => navigate('/donor/register-sponsor')}
        />
      ) : (
        <div className="approved-grid">
          {filtered.map((item) => {
            const st = String(item.trangThai || '').toUpperCase();
            const needsAction = st === 'DADUYET' || st === 'CANBOSUNG';
            return (
              <div key={item.maTaiTro} className={`approved-card ${st === 'CANBOSUNG' ? 'approved-card--alert' : ''}`}>
                <div className="approved-card-top">
                  <span className="approved-id">Mã #TT{item.maTaiTro}</span>
                  {getStatusBadge(item.trangThai)}
                </div>

                <h3 className="approved-campaign-title">{item.tieuDeBaiTaiTro || `Chiến dịch #${item.maBaiTaiTro}`}</h3>

                <div className="approved-meta">
                  <div>
                    <span className="meta-label">Số tiền dự kiến:</span>
                    <strong className="meta-value">{formatCurrency(item.soTienDk)}</strong>
                  </div>
                  {st === 'DANHAN' && item.soTienTt > 0 && (
                    <div>
                      <span className="meta-label">Số tiền thực nhận:</span>
                      <strong className="meta-value text-success">{formatCurrency(item.soTienTt)}</strong>
                    </div>
                  )}
                  <div>
                    <span className="meta-label">Ngày đăng ký:</span>
                    <span>{formatDate(item.ngayGui)}</span>
                  </div>
                </div>

                {st === 'CANBOSUNG' && item.lyDo && (
                  <div className="approved-reason-box">
                    <strong>Yêu cầu từ cán bộ:</strong> {item.lyDo}
                  </div>
                )}

                <div className="approved-card-actions">
                  <Button
                    variant={needsAction ? 'primary' : 'outline'}
                    fullWidth
                    onClick={() => navigate(`/donor/approved-donations/${item.maTaiTro}`)}
                  >
                    {st === 'DADUYET'
                      ? 'Thanh toán & Gửi minh chứng'
                      : st === 'CANBOSUNG'
                      ? 'Bổ sung minh chứng ngay'
                      : 'Xem chi tiết & Minh chứng'}
                    <FiArrowRight />
                  </Button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};

export default ApprovedDonations;
