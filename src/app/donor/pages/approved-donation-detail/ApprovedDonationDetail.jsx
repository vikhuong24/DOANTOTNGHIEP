// ApprovedDonationDetail: Chi tiết đăng ký tài trợ đã duyệt, thông tin chuyển khoản & tải minh chứng thanh toán
import { useCallback, useRef, useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  FiArrowLeft,
  FiCopy,
  FiUpload,
  FiX,
  FiCheckCircle,
  FiClock,
  FiAlertTriangle,
  FiCreditCard,
  FiSend,
} from 'react-icons/fi';
import Loading from '../../../../components/Loading/Loading';
import Button from '../../../../components/Button/Button';
import Input from '../../../../components/Input/Input';
import Card from '../../../../components/Card/Card';
import { useNotification } from '../../../../components/Notification/Notification';
import { getDonorDonationDetail, submitPaymentProof } from '../../../../services/donationService';
import { uploadImage } from '../../../../services/fileService';
import { formatCurrency } from '../../../../utils/formatCurrency';
import { formatDate } from '../../../../utils/formatDate';
import { formatImageUrl } from '../../../../utils/formatters';
import './ApprovedDonationDetail.css';

const ApprovedDonationDetail = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const { addToast } = useNotification();

  const [loading, setLoading] = useState(true);
  const [detail, setDetail] = useState(null);
  const [errorMsg, setErrorMsg] = useState('');

  // Form minh chứng
  const [anhGiaoDich, setAnhGiaoDich] = useState('');
  const [anhPreview, setAnhPreview] = useState('');
  const [ghiChu, setGhiChu] = useState('');
  const [uploading, setUploading] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [errors, setErrors] = useState({});

  const latestRequest = useRef(0);
  const fetchDetail = useCallback(async () => {
    const request = ++latestRequest.current;
    try {
      setLoading(true);
      setErrorMsg('');
      const data = await getDonorDonationDetail(id);
      if (request !== latestRequest.current) return;
      setDetail(data);
      setAnhGiaoDich('');
      setAnhPreview('');
      setGhiChu('');
      setErrors({});
      if (data?.anhGiaoDich) {
        setAnhGiaoDich(data.rawAnhGiaoDich || data.anhGiaoDich);
        setAnhPreview(formatImageUrl(data.anhGiaoDich));
      }
    } catch (err) {
      if (request !== latestRequest.current) return;
      setErrorMsg(err?.response?.data?.message || err?.message || 'Không thể tải chi tiết đăng ký tài trợ.');
    } finally {
      if (request === latestRequest.current) setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    fetchDetail();
  }, [fetchDetail]);

  const handleCopy = (text, label) => {
    if (!text) return;
    navigator.clipboard?.writeText(String(text));
    addToast(`Đã sao chép ${label}`, 'success');
  };

  const handleFileUpload = async (e) => {
    const file = e.target.files[0];
    if (!file) return;

    if (file.size > 5 * 1024 * 1024) {
      setErrors((prev) => ({ ...prev, anhGiaoDich: 'Kích thước ảnh tối đa 5MB' }));
      return;
    }

    const objectUrl = URL.createObjectURL(file);
    setAnhPreview(objectUrl);
    setUploading(true);
    try {
      const uploaded = await uploadImage(file, 'receipts');
      if (uploaded?.url) {
        setAnhGiaoDich(uploaded.url);
        setAnhPreview(formatImageUrl(uploaded.url));
        addToast('Tải ảnh minh chứng lên thành công!', 'success');
      }
      setErrors((prev) => ({ ...prev, anhGiaoDich: null }));
    } catch (err) {
      setAnhPreview('');
      setAnhGiaoDich('');
      addToast(err?.message || 'Lỗi tải ảnh minh chứng', 'error');
    } finally {
      setUploading(false);
    }
  };

  const handleSubmitProof = async (e) => {
    e.preventDefault();
    const errs = {};
    if (!anhGiaoDich || !String(anhGiaoDich).trim()) {
      errs.anhGiaoDich = 'Vui lòng tải lên ảnh biên lai / xác nhận giao dịch';
    }
    setErrors(errs);
    if (Object.keys(errs).length > 0) return;

    try {
      setSubmitting(true);
      const updated = await submitPaymentProof(id, {
        anhGiaoDich,
        ghiChu,
      });
      setDetail(updated);
      window.dispatchEvent(new CustomEvent('sidebar:refresh-badges'));
      addToast('Đã gửi minh chứng thanh toán! Vui lòng chờ cán bộ nhà trường đối soát xác nhận.', 'success');
    } catch (err) {
      addToast(err?.response?.data?.message || err?.message || 'Không thể gửi minh chứng thanh toán', 'error');
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <div className="approved-detail-page">
        <Loading text="Đang tải chi tiết đăng ký tài trợ..." />
      </div>
    );
  }

  if (errorMsg || !detail) {
    return (
      <div className="approved-detail-page">
        <Card>
          <p className="text-danger">{errorMsg || 'Không tìm thấy thông tin đăng ký tài trợ.'}</p>
          <Button variant="outline" onClick={() => navigate('/donor/approved-donations')}>
            <FiArrowLeft /> Quay lại danh sách
          </Button>
        </Card>
      </div>
    );
  }

  const st = String(detail.trangThai || '').toUpperCase();
  const canSubmitProof = st === 'DADUYET' || st === 'CANBOSUNG';
  const bank = detail.thongTinThanhToan;

  return (
    <div className="approved-detail-page">
      <div className="detail-top-bar">
        <Button variant="outline" size="sm" onClick={() => navigate('/donor/approved-donations')}>
          <FiArrowLeft /> Quay lại danh sách đã duyệt
        </Button>
        <span className="detail-code">Mã đăng ký: #TT{detail.maTaiTro}</span>
      </div>

      {/* Trạng thái & Lý do xử lý */}
      {st === 'TUCHOI' && (
        <div className="detail-alert detail-alert--danger">
          <FiAlertTriangle />
          <div>
            <strong>Đăng ký tài trợ đã bị từ chối</strong>
            <p>{detail.lyDo || 'Đăng ký không được phê duyệt. Bạn không thể tải minh chứng cho đăng ký này.'}</p>
          </div>
        </div>
      )}

      {st === 'CHODUYET' && (
        <div className="detail-alert detail-alert--warning">
          <FiClock />
          <div>
            <strong>Đăng ký đang chờ cán bộ xét duyệt</strong>
            <p>Thông tin chuyển khoản và chức năng tải minh chứng chỉ mở sau khi cán bộ phê duyệt đăng ký.</p>
          </div>
        </div>
      )}

      {st === 'CANBOSUNG' && (
        <div className="detail-alert detail-alert--danger">
          <FiAlertTriangle />
          <div>
            <strong>Cán bộ yêu cầu bổ sung / điều chỉnh minh chứng</strong>
            <p>{detail.lyDo || 'Vui lòng kiểm tra lại biên lai chuyển khoản và tải lên minh chứng mới.'}</p>
          </div>
        </div>
      )}

      {st === 'CHOXACNHAN' && (
        <div className="detail-alert detail-alert--info">
          <FiClock />
          <div>
            <strong>Đã gửi minh chứng thanh toán — Chờ cán bộ xác nhận</strong>
            <p>Cán bộ nhà trường đang đối soát giao dịch với sao kê ngân hàng để ghi nhận số tiền thực tế.</p>
          </div>
        </div>
      )}

      {st === 'DANHAN' && (
        <div className="detail-alert detail-alert--success">
          <FiCheckCircle />
          <div>
            <strong>Đã tiếp nhận tài trợ thành công!</strong>
            <p>
              Nhà trường đã đối soát và ghi nhận số tiền thực nhận:{' '}
              <strong>{formatCurrency(detail.soTienTt)}</strong> vào ngày {formatDate(detail.ngayNhan)}.
            </p>
          </div>
        </div>
      )}

      <div className="detail-grid">
        {/* Cột trái: Thông tin đăng ký */}
        <Card title="Thông tin đăng ký tài trợ">
          <div className="info-list">
            <div className="info-row">
              <span>Chiến dịch / Dự án:</span>
              <strong>{detail.tieuDeBaiTaiTro || `Chiến dịch #${detail.maBaiTaiTro}`}</strong>
            </div>
            <div className="info-row">
              <span>Danh mục tài trợ:</span>
              <strong>Tài trợ tiền mặt theo chiến dịch</strong>
            </div>
            <div className="info-row">
              <span>Tên hiển thị vinh danh:</span>
              <strong>{detail.tenHienThi || 'Nhà hảo tâm'}</strong>
            </div>
            <div className="info-row">
              <span>Số tiền đăng ký tài trợ:</span>
              <strong>{formatCurrency(detail.soTienDk)}</strong>
            </div>
            {st === 'DANHAN' && (
              <div className="info-row">
                <span>Số tiền thực tế nhà trường nhận:</span>
                <strong className="text-success">{formatCurrency(detail.soTienTt)}</strong>
              </div>
            )}
            <div className="info-row">
              <span>Ngày đăng ký:</span>
              <span>{formatDate(detail.ngayGui)}</span>
            </div>
            {detail.ghiChu && (
              <div className="info-row">
                <span>Ghi chú:</span>
                <span>{detail.ghiChu}</span>
              </div>
            )}
          </div>
        </Card>

        {/* Cột phải: Thông tin thanh toán của nhà trường */}
        {bank && (
          <Card title="Thông tin thanh toán của nhà trường">
            <div className="bank-box">
              <div className="bank-row">
                <span>Tên ngân hàng:</span>
                <strong>{bank.tenNganHang}</strong>
              </div>
              <div className="bank-row">
                <span>Số tài khoản:</span>
                <div className="bank-copy">
                  <strong>{bank.soTaiKhoan}</strong>
                  <button type="button" onClick={() => handleCopy(bank.soTaiKhoan, 'số tài khoản')}>
                    <FiCopy /> Sao chép
                  </button>
                </div>
              </div>
              <div className="bank-row">
                <span>Chủ tài khoản:</span>
                <strong>{bank.chuTaiKhoan}</strong>
              </div>
              <div className="bank-row">
                <span>Nội dung chuyển khoản:</span>
                <div className="bank-copy">
                  <code>{bank.noiDungChuyenKhoan}</code>
                  <button type="button" onClick={() => handleCopy(bank.noiDungChuyenKhoan, 'nội dung chuyển khoản')}>
                    <FiCopy /> Sao chép
                  </button>
                </div>
              </div>
            </div>
            <p className="text-muted text-sm" style={{ marginTop: '0.75rem' }}>
              <FiCreditCard /> Vui lòng chuyển khoản đúng thông tin trên và ghi chính xác nội dung chuyển khoản để cán bộ đối soát nhanh chóng.
            </p>
          </Card>
        )}
      </div>

      {/* Form tải ảnh minh chứng thanh toán */}
      {canSubmitProof && (
        <Card title="Tải ảnh minh chứng thanh toán" className="mt-md">
          <form onSubmit={handleSubmitProof} className="proof-form">
            <div className="input-wrap">
              <label className="input-label">Ảnh biên lai / Xác nhận giao dịch *</label>
              <label className="proof-upload-btn" style={{ cursor: uploading ? 'not-allowed' : 'pointer' }}>
                <FiUpload /> {uploading ? 'Đang tải ảnh lên...' : 'Chọn ảnh minh chứng từ máy'}
                <input
                  type="file"
                  accept="image/png, image/jpeg, image/webp"
                  onChange={handleFileUpload}
                  disabled={uploading}
                  style={{ display: 'none' }}
                />
              </label>
              {errors.anhGiaoDich && <p className="input-error">{errors.anhGiaoDich}</p>}

              {anhPreview && (
                <div className="proof-preview-wrap">
                  <img src={anhPreview} alt="Minh chứng thanh toán" className="proof-preview-img" />
                  <button
                    type="button"
                    className="proof-remove-btn"
                    onClick={() => {
                      setAnhPreview('');
                      setAnhGiaoDich('');
                    }}
                  >
                    <FiX />
                  </button>
                </div>
              )}
            </div>

            <Input
              label="Ghi chú giao dịch (Tùy chọn)"
              name="ghiChu"
              type="textarea"
              rows={2}
              placeholder="Ví dụ: Đã chuyển khoản qua Vietcombank lúc 14:30..."
              value={ghiChu}
              onChange={(e) => setGhiChu(e.target.value)}
            />

            <Button type="submit" variant="primary" size="lg" loading={submitting} disabled={uploading}>
              <FiSend /> Gửi minh chứng thanh toán
            </Button>
          </form>
        </Card>
      )}

      {/* Hiển thị minh chứng đã gửi khi ở CHOXACNHAN hoặc DANHAN */}
      {(st === 'CHOXACNHAN' || st === 'DANHAN') && detail.anhGiaoDich && (
        <Card title="Minh chứng thanh toán đã gửi" className="mt-md">
          <div className="submitted-proof-box">
            <img
              src={formatImageUrl(detail.anhGiaoDich)}
              alt="Ảnh minh chứng đã gửi"
              className="proof-preview-img"
            />
            <div>
              <p><strong>Số tiền đăng ký:</strong> {formatCurrency(detail.soTienDk)}</p>
              {st === 'DANHAN' && (
                <p><strong>Số tiền thực nhận được ghi nhận:</strong> <span className="text-success">{formatCurrency(detail.soTienTt)}</span></p>
              )}
            </div>
          </div>
        </Card>
      )}
    </div>
  );
};

export default ApprovedDonationDetail;
