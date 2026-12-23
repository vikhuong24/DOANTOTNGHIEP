// RegisterSponsor: Đăng ký đóng góp tài trợ cho chương trình gây quỹ
// Kết nối trực tiếp API Backend Spring Boot: POST /donor/donations/register
import { useState, useEffect } from 'react';
import { useSearchParams, useNavigate } from 'react-router-dom';
import { FiCheckCircle, FiAlertTriangle, FiHeart } from 'react-icons/fi';
import Input from '../../../../components/Input/Input';
import Button from '../../../../components/Button/Button';
import Loading from '../../../../components/Loading/Loading';
import { useAuth } from '../../../../contexts/AuthContext';
import { useNotification } from '../../../../components/Notification/Notification';
import { getAllCampaigns, getCampaignById } from '../../../../services/campaignService';
import { registerDonation } from '../../../../services/donationService';
import { formatCurrency } from '../../../../utils/formatCurrency';
import './RegisterSponsor.css';

const QUICK_AMOUNTS = [100000, 200000, 500000, 1000000, 2000000, 5000000];

const RegisterSponsor = () => {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const { addToast } = useNotification();

  const campaignIdParam = searchParams.get('campaignId');

  const [campaigns, setCampaigns] = useState([]);
  const [selectedCampaign, setSelectedCampaign] = useState(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [successInfo, setSuccessInfo] = useState(null);

  // Form state
  const [soTienDK, setSoTienDK] = useState('');
  const [customName, setCustomName] = useState('');
  const [isAnonymous, setIsAnonymous] = useState(false);
  const [note, setNote] = useState('');
  const [errors, setErrors] = useState({});

  useEffect(() => {
    let isMounted = true;
    const fetchCampaigns = async () => {
      try {
        setLoading(true);
        const res = await getAllCampaigns({ size: 100 });
        const list = res.data || [];
        if (!isMounted) return;

        setCampaigns(list);

        if (campaignIdParam) {
          const matched = list.find((c) => String(c.maBaiTaiTro) === String(campaignIdParam));
          if (matched) {
            setSelectedCampaign(matched);
          } else {
            try {
              const single = await getCampaignById(campaignIdParam);
              if (isMounted && single) setSelectedCampaign(single);
            } catch {
              // Nếu không tìm thấy, chọn chiến dịch đầu tiên đang hoạt động
              const firstActive = list.find((c) => String(c.trangThai).toUpperCase() !== 'KETTHUC');
              if (firstActive) setSelectedCampaign(firstActive);
            }
          }
        } else if (list.length > 0) {
          const firstActive = list.find((c) => String(c.trangThai).toUpperCase() !== 'KETTHUC') || list[0];
          setSelectedCampaign(firstActive);
        }
      } catch (err) {
        console.error('Lỗi khi tải danh sách chiến dịch:', err);
        addToast('Không thể tải danh sách chương trình gây quỹ', 'error');
      } finally {
        if (isMounted) setLoading(false);
      }
    };

    fetchCampaigns();
    return () => {
      isMounted = false;
    };
  }, [campaignIdParam, addToast]);

  const isCampaignEnded =
    selectedCampaign &&
    (String(selectedCampaign.trangThai).toUpperCase() === 'KETTHUC' ||
      String(selectedCampaign.trangthai).toUpperCase() === 'KETTHUC');

  const handleCampaignChange = (e) => {
    const id = Number(e.target.value);
    const found = campaigns.find((c) => c.maBaiTaiTro === id);
    if (found) {
      setSelectedCampaign(found);
      if (errors.campaign) setErrors((prev) => ({ ...prev, campaign: null }));
    }
  };

  const validateForm = () => {
    const errs = {};

    if (!selectedCampaign) {
      errs.campaign = 'Vui lòng chọn chương trình gây quỹ cần tài trợ';
    } else if (isCampaignEnded) {
      errs.campaign = 'Chương trình này đã kết thúc, không thể tiếp nhận thêm tài trợ';
    }

    const numAmount = Number(soTienDK);
    if (!soTienDK || isNaN(numAmount) || numAmount < 1000) {
      errs.soTienDK = 'Số tiền tài trợ tối thiểu là 1.000 VNĐ theo quy định';
    }

    if (note && note.length > 1000) {
      errs.note = 'Lời nhắn không được vượt quá 1,000 ký tự';
    }

    setErrors(errs);
    return Object.keys(errs).length === 0;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!validateForm()) return;

    setSubmitting(true);
    try {
      // Xác định tên hiển thị theo lựa chọn
      let tenHienThi = undefined;
      if (isAnonymous) {
        tenHienThi = 'Nhà hảo tâm ẩn danh';
      } else if (customName.trim()) {
        tenHienThi = customName.trim().slice(0, 100);
      } else if (user?.hoten || user?.name) {
        tenHienThi = (user.hoten || user.name).trim().slice(0, 100);
      }

      const payload = {
        maBaiTaiTro: Number(selectedCampaign.maBaiTaiTro),
        tenHienThi,
        soTienDk: Number(soTienDK),
        ghiChu: note.trim().slice(0, 1000) || undefined,
      };

      const result = await registerDonation(payload);

      setSuccessInfo({
        maTaiTro: result.maTaiTro,
        trangThai: result.trangThai || 'CHODUYET',
        campaignTitle: selectedCampaign.tieuDe || selectedCampaign.tieude,
        amount: Number(soTienDK),
        message: result.message || 'Đăng ký tài trợ thành công!',
      });

      addToast('Đăng ký tài trợ thành công! Vui lòng chờ cán bộ xét duyệt trước khi chuyển khoản.', 'success');
    } catch (err) {
      console.error('Lỗi đăng ký tài trợ:', err);
      const errMsg =
        err?.response?.data?.message || err?.message || 'Đăng ký tài trợ không thành công. Vui lòng thử lại!';
      addToast(errMsg, 'error');
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <div className="sponsor-page">
        <Loading text="Đang tải thông tin chương trình gây quỹ..." />
      </div>
    );
  }

  // Màn hình xác nhận thành công
  if (successInfo) {
    return (
      <div className="sponsor-page">
        <div className="sponsor-card sponsor-success-card">
          <div className="sponsor-success-icon">
            <FiCheckCircle />
          </div>
          <h2 className="sponsor-success-title">Đăng Ký Đóng Góp Thành Công!</h2>
          <p className="sponsor-success-desc">
            {successInfo.message}
          </p>

          <div className="sponsor-success-box">
            <div className="sponsor-success-row">
              <span className="sponsor-success-label">Mã lượt tài trợ:</span>
              <strong>#{successInfo.maTaiTro}</strong>
            </div>
            <div className="sponsor-success-row">
              <span className="sponsor-success-label">Chương trình:</span>
              <strong className="sponsor-success-campaign">{successInfo.campaignTitle}</strong>
            </div>
            <div className="sponsor-success-row">
              <span className="sponsor-success-label">Số tiền đăng ký:</span>
              <strong className="sponsor-success-amount">
                {formatCurrency(successInfo.amount)}
              </strong>
            </div>
            <div className="sponsor-success-row">
              <span className="sponsor-success-label">Trạng thái xử lý:</span>
              <span className="badge badge--warning">Chờ cán bộ xét duyệt</span>
            </div>
          </div>

          <p className="text-muted text-sm" style={{ marginTop: '0.75rem', marginBottom: '1rem' }}>
            Sau khi cán bộ nhà trường phê duyệt đăng ký, bạn vào mục <strong>Tài trợ đã được duyệt</strong> để xem thông tin chuyển khoản và tải lên ảnh minh chứng thanh toán.
          </p>

          <div className="sponsor-success-actions">
            <Button
              variant="outline"
              onClick={() => {
                setSuccessInfo(null);
                setSoTienDK('');
                setNote('');
              }}
            >
              Đăng ký thêm
            </Button>
            <Button variant="outline" onClick={() => navigate('/donor/donation-history')}>
              Theo dõi đăng ký
            </Button>
            <Button variant="primary" onClick={() => navigate('/donor/approved-donations')}>
              Tài trợ đã được duyệt
            </Button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="sponsor-page">
      <div className="sponsor-card">
        <h1 className="sponsor-title">Đăng ký tài trợ gây quỹ</h1>
        <p className="sponsor-desc">
          Gửi đăng ký dự kiến tài trợ cho chương trình gây quỹ. Bạn chưa cần chuyển khoản hay tải ảnh biên lai ở bước này — sau khi cán bộ xét duyệt, hệ thống sẽ cung cấp thông tin thanh toán chính thức của nhà trường.
        </p>

        {/* Cảnh báo nếu chiến dịch đã kết thúc */}
        {isCampaignEnded && (
          <div className="sponsor-ended-alert">
            <FiAlertTriangle /> Chương trình này đã hoàn tất tiếp nhận tài trợ. Vui lòng chọn một chương trình đang hoạt động khác dưới đây.
          </div>
        )}

        {/* Campaign Selection Preview */}
        {selectedCampaign && (
          <div className="campaign-preview-box">
            <img
              src={
                selectedCampaign.anhBia ||
                selectedCampaign.anhbia ||
                'https://images.unsplash.com/photo-1497633762265-9d179a990aa6?w=300'
              }
              alt={selectedCampaign.tieuDe || selectedCampaign.tieude}
              className="campaign-preview-thumb"
            />
            <div className="campaign-preview-info">
              <span
                className={`badge mb-sm ${isCampaignEnded ? 'badge--secondary' : 'badge--primary'}`}
              >
                {isCampaignEnded ? 'Đã kết thúc' : 'Đang gây quỹ'}
              </span>
              <h4>{selectedCampaign.tieuDe || selectedCampaign.tieude}</h4>
              <p>
                Mục tiêu vận động:{' '}
                <strong>
                  {formatCurrency(
                    selectedCampaign.mucTieu || selectedCampaign.muctieu || selectedCampaign.targetAmount || 0
                  )}
                </strong>
              </p>
            </div>
          </div>
        )}

        <form onSubmit={handleSubmit} className="sponsor-form" noValidate>
          {/* Chọn chiến dịch nếu muốn thay đổi */}
          <div className="input-wrap">
            <label className="input-label">Chương trình tiếp nhận tài trợ</label>
            <select
              className="input-field"
              value={selectedCampaign?.maBaiTaiTro || ''}
              onChange={handleCampaignChange}
            >
              {campaigns.map((c) => {
                const ended =
                  String(c.trangThai).toUpperCase() === 'KETTHUC' ||
                  String(c.trangthai).toUpperCase() === 'KETTHUC';
                return (
                  <option key={c.maBaiTaiTro} value={c.maBaiTaiTro}>
                    {c.tieuDe || c.tieude} {ended ? '(Đã kết thúc)' : ''}
                  </option>
                );
              })}
            </select>
            {errors.campaign && <p className="input-error">{errors.campaign}</p>}
          </div>

          {/* Nhập số tiền đăng ký */}
          <div>
            <Input
              label="Số tiền đăng ký tài trợ (VNĐ)"
              name="soTienDK"
              type="number"
              placeholder="Nhập số tiền đóng góp (Tối thiểu 1,000 VNĐ)"
              value={soTienDK}
              onChange={(e) => {
                setSoTienDK(e.target.value);
                if (errors.soTienDK) setErrors((prev) => ({ ...prev, soTienDK: null }));
              }}
              error={errors.soTienDK}
              required
              disabled={isCampaignEnded}
            />
            <div className="quick-amount-buttons">
              {QUICK_AMOUNTS.map((val) => (
                <button
                  key={val}
                  type="button"
                  className="quick-amount-btn"
                  disabled={isCampaignEnded}
                  onClick={() => {
                    setSoTienDK(String(val));
                    if (errors.soTienDK) setErrors((prev) => ({ ...prev, soTienDK: null }));
                  }}
                >
                  {val.toLocaleString('vi-VN')} đ
                </button>
              ))}
            </div>
          </div>

          {/* Tên hiển thị vinh danh */}
          <div className="input-wrap">
            <Input
              label="Tên hiển thị công khai trên danh sách vinh danh (Tùy chọn)"
              name="customName"
              placeholder={user?.hoten || user?.name || 'Để trống sẽ lấy họ tên tài khoản của bạn'}
              value={customName}
              onChange={(e) => setCustomName(e.target.value)}
              disabled={isAnonymous || isCampaignEnded}
            />
            <div className="sponsor-anonymous-box mt-sm">
              <label className="register-terms sponsor-terms-label" style={{ cursor: isCampaignEnded ? 'not-allowed' : 'pointer' }}>
                <input
                  type="checkbox"
                  checked={isAnonymous}
                  disabled={isCampaignEnded}
                  onChange={(e) => setIsAnonymous(e.target.checked)}
                />
                <span>
                  <strong>Ủng hộ ẩn danh:</strong> Hiển thị là "Nhà hảo tâm ẩn danh" trên bảng sao kê và vinh danh công khai.
                </span>
              </label>
            </div>
          </div>

          {/* Lời nhắn / Ghi chú */}
          <Input
            label="Lời nhắn gửi tới các em học sinh & nhà trường"
            name="note"
            type="textarea"
            rows={3}
            placeholder="Chia sẻ thông điệp yêu thương hoặc lưu ý xác nhận (tối đa 1,000 ký tự)..."
            value={note}
            disabled={isCampaignEnded}
            onChange={(e) => {
              setNote(e.target.value);
              if (errors.note) setErrors((prev) => ({ ...prev, note: null }));
            }}
            error={errors.note}
          />

          <Button
            type="submit"
            variant="primary"
            size="lg"
            fullWidth
            loading={submitting}
            disabled={isCampaignEnded}
          >
            <FiHeart /> Xác nhận đăng ký tài trợ
          </Button>
        </form>
      </div>
    </div>
  );
};

export default RegisterSponsor;