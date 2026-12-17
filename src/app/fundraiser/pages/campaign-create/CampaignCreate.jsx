// Trang Khởi tạo bài kêu gọi gây quỹ (Fundraiser) theo ERD mới
// BẢNG TT_TAITRO: maBaiTaiTro, tieude, noidung, anhbia, muctieu, tongtienDaNhan, trangthai, maCanBo, maHieuTruong, ngaybatdau, ngaykethuc
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../../../contexts/AuthContext';
import { createCampaign } from '../../../../services/campaignService';
import { uploadImage } from '../../../../services/fileService';
import { useNotification } from '../../../../components/Notification/Notification';
import { formatImageUrl } from '../../../../utils/formatters';
import Card from '../../../../components/Card/Card';
import Input from '../../../../components/Input/Input';
import Button from '../../../../components/Button/Button';
import AiCampaignDraftModal from './AiCampaignDraftModal';
import { FiZap, FiSend, FiSave, FiUpload } from 'react-icons/fi';
import './CampaignCreate.css';

const CampaignCreate = () => {
  const { user, roleCode } = useAuth();
  const navigate = useNavigate();
  const { addToast } = useNotification();

  const isCanBo =
    String(roleCode || user?.maVaiTro || user?.role || user?.vaiTro || '').toUpperCase() === 'CANBO';

  const [loading, setLoading] = useState(false);
  const [uploadingCover, setUploadingCover] = useState(false);
  const [aiModalOpen, setAiModalOpen] = useState(false);

  const [formData, setFormData] = useState({
    tieude: '',
    noidung: '',
    anhbia: 'https://images.unsplash.com/photo-1577896851231-70ef18881754?w=800&auto=format&fit=crop&q=60',
    muctieu: 50000000,
    ngaybatdau: new Date().toISOString().split('T')[0],
    ngaykethuc: new Date(Date.now() + 30 * 24 * 60 * 60 * 1000).toISOString().split('T')[0],
  });

  const [errors, setErrors] = useState({});

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({
      ...prev,
      [name]: name === 'muctieu' ? Number(value) : value,
    }));
    if (errors[name]) setErrors((prev) => ({ ...prev, [name]: '' }));
  };

  const handleCoverUpload = async (e) => {
    const file = e.target.files[0];
    if (!file) return;
    if (file.size > 5 * 1024 * 1024) {
      addToast('Kích thước ảnh bìa tối đa 5MB', 'warning');
      return;
    }
    try {
      setUploadingCover(true);
      const uploaded = await uploadImage(file, 'campaigns');
      if (uploaded?.url) {
        setFormData((prev) => ({ ...prev, anhbia: uploaded.url }));
        addToast('Tải lên ảnh bìa thành công!', 'success');
      }
    } catch (err) {
      addToast(err?.message || 'Không thể tải ảnh bìa lên máy chủ', 'error');
    } finally {
      setUploadingCover(false);
    }
  };

  // AI Hỗ trợ viết bài (chỉ dành cho CANBO)
  const handleOpenAiModal = () => {
    if (!isCanBo) {
      addToast('Chức năng này chỉ dành cho Cán bộ gây quỹ (CANBO).', 'warning');
      return;
    }
    setAiModalOpen(true);
  };

  const handleApplyAiDraft = ({ tieude, noidung, muctieu }) => {
    setFormData((prev) => ({
      ...prev,
      ...(tieude !== undefined ? { tieude } : {}),
      ...(noidung !== undefined ? { noidung } : {}),
      ...(muctieu !== undefined ? { muctieu } : {}),
    }));
    setErrors((prev) => ({
      ...prev,
      ...(tieude !== undefined ? { tieude: '' } : {}),
      ...(noidung !== undefined ? { noidung: '' } : {}),
      ...(muctieu !== undefined ? { muctieu: '' } : {}),
    }));
  };

  const validate = () => {
    const errs = {};
    const titleTrimmed = formData.tieude.trim();
    if (!titleTrimmed) {
      errs.tieude = 'Vui lòng nhập tiêu đề chiến dịch';
    } else if (titleTrimmed.length < 5 || titleTrimmed.length > 255) {
      errs.tieude = 'Tiêu đề chiến dịch phải từ 5 đến 255 ký tự';
    }

    if (!formData.noidung.trim()) {
      errs.noidung = 'Vui lòng nhập nội dung chi tiết';
    }

    if (!formData.muctieu || Number(formData.muctieu) < 1000) {
      errs.muctieu = 'Số tiền mục tiêu tối thiểu là 1,000 VNĐ';
    }

    if (!formData.ngaybatdau) errs.ngaybatdau = 'Vui lòng chọn ngày bắt đầu';
    if (!formData.ngaykethuc) errs.ngaykethuc = 'Vui lòng chọn ngày kết thúc';

    if (formData.ngaybatdau && formData.ngaykethuc && new Date(formData.ngaykethuc) < new Date(formData.ngaybatdau)) {
      errs.ngaykethuc = 'Ngày kết thúc không được nhỏ hơn ngày bắt đầu';
    }

    setErrors(errs);
    return Object.keys(errs).length === 0;
  };

  const handleSubmit = async (trangthai = 'CHODUYET') => {
    if (!validate()) {
      addToast('Vui lòng kiểm tra lại các trường thông tin bắt buộc', 'error');
      return;
    }

    try {
      setLoading(true);
      const normalizedStatus = String(trangthai).toUpperCase();
      const payload = {
        ...formData,
        trangThai: normalizedStatus,
      };

      await createCampaign(payload);
      addToast(
        normalizedStatus === 'NHAP'
          ? 'Đã lưu bản nháp bài gây quỹ thành công!'
          : 'Đã gửi bài gây quỹ lên Ban Giám Hiệu phê duyệt!',
        'success'
      );
      navigate('/fundraiser/campaign-update');
    } catch (err) {
      const msg = err?.response?.data?.message || err?.message || 'Có lỗi xảy ra khi tạo chiến dịch';
      addToast(msg, 'error');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="campaign-create-page">
      <div className="page-header">
        <div>
          <h1 className="page-title">Tạo Bài Kêu Gọi Gây Quỹ</h1>
          <p className="page-subtitle">
            Khởi tạo chiến dịch vận động tài trợ kinh phí cho các em học sinh trường chuyên biệt Nguyễn Đình Chiểu
          </p>
        </div>

        {isCanBo && (
          <div className="page-actions">
            <Button
              variant="outline"
              onClick={handleOpenAiModal}
              className="btn-ai-sparkle"
            >
              <FiZap /> Soạn thảo cùng Trợ lý AI
            </Button>
          </div>
        )}
      </div>

      <div className="create-grid">
        {/* Form Nhập Thông Tin Bài Viết */}
        <div className="create-main-col">
          <Card title="Thông tin cơ bản chiến dịch">
            <div className="form-group-flex">
              <Input
                label="Tiêu đề bài kêu gọi gây quỹ"
                name="tieude"
                value={formData.tieude}
                onChange={handleChange}
                placeholder="VD: Trang bị 15 máy tính cho phòng học kỹ năng số"
                error={errors.tieude}
                required
              />

              <div className="two-cols">
                <Input
                  type="date"
                  label="Ngày bắt đầu gây quỹ"
                  name="ngaybatdau"
                  value={formData.ngaybatdau}
                  onChange={handleChange}
                  error={errors.ngaybatdau}
                  required
                />
                <Input
                  type="date"
                  label="Ngày kết thúc dự kiến"
                  name="ngaykethuc"
                  value={formData.ngaykethuc}
                  onChange={handleChange}
                  error={errors.ngaykethuc}
                  required
                />
              </div>

              <Input
                type="number"
                label="Mục tiêu vận động gây quỹ (VNĐ)"
                name="muctieu"
                value={formData.muctieu}
                onChange={handleChange}
                placeholder="VD: 150000000"
                error={errors.muctieu}
                required
              />

              <div className="input-wrap">
                <label className="input-label">Ảnh bìa chiến dịch (Tải từ máy hoặc nhập URL)</label>
                <div className="cover-upload-row">
                  <label className="btn btn--outline btn--sm cover-upload-btn" style={{ cursor: uploadingCover ? 'not-allowed' : 'pointer' }}>
                    <FiUpload /> {uploadingCover ? 'Đang tải lên...' : 'Chọn ảnh từ máy'}
                    <input
                      type="file"
                      accept="image/png, image/jpeg, image/webp"
                      onChange={handleCoverUpload}
                      disabled={uploadingCover}
                      style={{ display: 'none' }}
                    />
                  </label>
                  <span className="cover-upload-hint">Hoặc dán URL bên dưới</span>
                </div>
                <Input
                  name="anhbia"
                  value={formData.anhbia}
                  onChange={handleChange}
                  placeholder="https://... hoặc /uploads/campaigns/..."
                  helpText="Ảnh tải lên từ máy sẽ được lưu trực tiếp trên máy chủ Backend"
                />
              </div>

              <div className="textarea-wrap">
                <label className="input-label">
                  Nội dung chi tiết & Thông điệp kêu gọi <span className="input-required">*</span>
                </label>
                <textarea
                  name="noidung"
                  className={`input-field custom-textarea ${errors.noidung ? 'input-field--error' : ''}`}
                  rows={8}
                  value={formData.noidung}
                  onChange={handleChange}
                  placeholder="Mô tả hoàn cảnh khó khăn của học sinh, mục đích gây quỹ và kế hoạch giải ngân cụ thể..."
                />
                {errors.noidung && <span className="input-error">{errors.noidung}</span>}
              </div>
            </div>
          </Card>
        </div>

        {/* Cột Xem Trước (Live Preview) */}
        <div className="create-sidebar-col">
          <Card title="Xem trước bài hiển thị">
            <div className="preview-card-wrap">
              <div className="preview-img-box">
                <img
                  src={formatImageUrl(formData.anhbia, 'https://placehold.co/600x400?text=Chua+co+anh')}
                  alt="Ảnh bìa"
                  onError={(e) => {
                    e.target.src = 'https://placehold.co/600x400?text=Loi+Anh';
                  }}
                />
                <span className="preview-badge">Chờ duyệt</span>
              </div>

              <div className="preview-body">
                <h3 className="preview-title">
                  {formData.tieude || 'Tiêu đề chiến dịch sẽ hiển thị tại đây'}
                </h3>
                <p className="preview-desc">
                  {formData.noidung
                    ? formData.noidung.slice(0, 140) + '...'
                    : 'Bản xem trước tóm tắt thông điệp kêu gọi đóng góp...'}
                </p>

                <div className="preview-target-box">
                  <div className="target-label">Mục tiêu vận động:</div>
                  <div className="target-amount">
                    {Number(formData.muctieu || 0).toLocaleString('vi-VN')} VNĐ
                  </div>
                </div>

                <div className="preview-footer-meta">
                  <span>Bắt đầu: {formData.ngaybatdau}</span>
                  <span>Kết thúc: {formData.ngaykethuc}</span>
                </div>
              </div>
            </div>

            <div className="submit-action-buttons">
              <Button
                variant="outline"
                fullWidth
                loading={loading}
                onClick={() => handleSubmit('NHAP')}
              >
                <FiSave /> Lưu bản nháp
              </Button>
              <Button
                variant="primary"
                fullWidth
                size="lg"
                loading={loading}
                onClick={() => handleSubmit('CHODUYET')}
              >
                <FiSend /> Gửi phê duyệt ngay
              </Button>
            </div>
          </Card>
        </div>
      </div>

      {/* Modal Trợ lý AI hỗ trợ soạn thảo bài đăng (chỉ dành cho CANBO) */}
      {isCanBo && (
        <AiCampaignDraftModal
          isOpen={aiModalOpen}
          onClose={() => setAiModalOpen(false)}
          currentFormTitle={formData.tieude}
          currentFormContent={formData.noidung}
          onApplyDraft={handleApplyAiDraft}
        />
      )}
    </div>
  );
};

export default CampaignCreate;
