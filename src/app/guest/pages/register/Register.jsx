// Register: Đăng ký tài khoản Nhà hảo tâm đồng hành cùng trường Nguyễn Đình Chiểu
import { useState, useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import Input from '../../../../components/Input/Input';
import Button from '../../../../components/Button/Button';
import { useNotification } from '../../../../components/Notification/Notification';
import { useAuth } from '../../../../contexts/AuthContext';
import { validateEmail, validatePhone, validatePassword, validateRequired } from '../../../../utils/validators';
import { FiHeart, FiFileText, FiCheckCircle, FiShield, FiUserPlus, FiArrowLeft, FiArrowRight } from 'react-icons/fi';
import './Register.css';

const Register = () => {
  const navigate = useNavigate();
  const { addToast } = useNotification();
  const { register: registerAction, isAuthenticated } = useAuth();

  const [formData, setFormData] = useState({
    hoten: '',
    email: '',
    sdt: '',
    matkhau: '',
    xacnhanMatkhau: '',
    agreeTerms: true,
  });

  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (isAuthenticated) {
      navigate('/campaigns', { replace: true });
    }
  }, [isAuthenticated, navigate]);

  const handleChange = (e) => {
    const { name, value, type, checked } = e.target;
    setFormData((prev) => ({
      ...prev,
      [name]: type === 'checkbox' ? checked : value,
    }));
    if (errors[name]) {
      setErrors((prev) => ({ ...prev, [name]: null, general: null }));
    }
  };

  const validateForm = () => {
    const newErrors = {};

    const nameErr = validateRequired(formData.hoten, 'Họ và tên');
    if (nameErr) newErrors.hoten = nameErr;

    const emailErr = validateEmail(formData.email);
    if (emailErr) newErrors.email = emailErr;

    const phoneErr = validatePhone(formData.sdt);
    if (phoneErr) newErrors.sdt = phoneErr;

    const passErr = validatePassword(formData.matkhau);
    if (passErr) newErrors.matkhau = passErr;

    if (!formData.xacnhanMatkhau) {
      newErrors.xacnhanMatkhau = 'Vui lòng xác nhận lại mật khẩu';
    } else if (formData.matkhau !== formData.xacnhanMatkhau) {
      newErrors.xacnhanMatkhau = 'Mật khẩu xác nhận không trùng khớp';
    }

    if (!formData.agreeTerms) {
      newErrors.agreeTerms = 'Bạn cần đồng ý với quy chế minh bạch tài trợ của trường';
    }

    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!validateForm()) return;

    setLoading(true);
    try {
      const res = await registerAction({
        hoten: formData.hoten,
        email: formData.email,
        sdt: formData.sdt,
        matkhau: formData.matkhau,
      });

      addToast(res?.message || 'Đăng ký tài khoản Nhà hảo tâm thành công! Mời bạn đăng nhập để tiếp tục.', 'success');
      navigate('/login');
    } catch (err) {
      const newErrors = {};

      if (err?.errors && typeof err.errors === 'object') {
        if (err.errors.hoTen) newErrors.hoten = err.errors.hoTen;
        if (err.errors.email) newErrors.email = err.errors.email;
        if (err.errors.sdt) newErrors.sdt = err.errors.sdt;
        if (err.errors.matKhau) newErrors.matkhau = err.errors.matKhau;
      }

      if (err?.code === 1002 || (err?.message && err.message.toLowerCase().includes('email'))) {
        newErrors.email = err.message || 'Email này đã được đăng ký trong hệ thống!';
      }

      const displayMessage = err?.message || 'Đăng ký thất bại, vui lòng kiểm tra lại thông tin';
      newErrors.general = displayMessage;
      setErrors((prev) => ({ ...prev, ...newErrors }));
      addToast(displayMessage, 'error');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-split-page">
      <div className="auth-split-wrapper">
        {/* Sub-header */}
        <div className="auth-sub-header">
          <Link to="/campaigns" className="auth-brand">
            <span className="auth-brand-icon">
              <FiHeart />
            </span>
            <span className="auth-brand-text">
              <strong>Quỹ Trường PT Chuyên Biệt Nguyễn Đình Chiểu</strong>
              <small>Thành phố Đà Nẵng</small>
            </span>
          </Link>

          <div className="auth-sub-actions">
            <Link to="/login" className="auth-sub-link">Đã có tài khoản? Đăng nhập</Link>
            <Link to="/campaigns" className="auth-home-btn">
              <FiArrowLeft /> Trang chủ
            </Link>
          </div>
        </div>

        <div className="auth-split-grid">
          {/* Cột trái: Giới thiệu lợi ích */}
          <div className="auth-info-panel">
            <h1 className="auth-info-title">
              Mỗi tấm lòng vàng — <span className="auth-accent">Một điểm tựa cho tương lai</span>
            </h1>
            <p className="auth-info-desc">
              Gia nhập cộng đồng Nhà hảo tâm để trực tiếp theo dõi từng khoản đóng góp biến thành sách chữ nổi Braille, thiết bị trợ thính và học bổng cho các em học sinh.
            </p>

            <div className="reg-benefit-list">
              <div className="reg-benefit-card">
                <span className="auth-feature-icon auth-feature-icon--indigo"><FiFileText /></span>
                <div>
                  <div className="auth-feature-title">Tra cứu sao kê thời gian thực</div>
                  <div className="auth-feature-sub">Xem toàn bộ lịch sử tiếp nhận và chứng từ giải ngân của từng chiến dịch.</div>
                </div>
              </div>

              <div className="reg-benefit-card">
                <span className="auth-feature-icon auth-feature-icon--teal"><FiCheckCircle /></span>
                <div>
                  <div className="auth-feature-title">Theo dõi tiến trình dự án đã ủng hộ</div>
                  <div className="auth-feature-sub">Nhận cập nhật minh chứng trao quà có đối soát từ nhà trường và phụ huynh.</div>
                </div>
              </div>

              <div className="reg-benefit-card">
                <span className="auth-feature-icon auth-feature-icon--amber"><FiShield /></span>
                <div>
                  <div className="auth-feature-title">Đề xuất tài trợ linh hoạt</div>
                  <div className="auth-feature-sub">Chủ động gửi đề xuất tài trợ theo mức kinh phí hoặc giá trị quy đổi cho từng nhu cầu của trường.</div>
                </div>
              </div>
            </div>

            <div className="reg-quote-box">
              "Sự tử tế, dù nhỏ bé đến đâu, cũng không bao giờ là lãng phí."
            </div>
          </div>

          {/* Cột phải: Form Đăng ký */}
          <div className="auth-form-card">
            <div className="auth-form-header">
              <h2>Tạo Tài Khoản Nhà Hảo Tâm</h2>
              <p>Điền thông tin cá nhân hoặc tổ chức để bắt đầu đồng hành cùng nhà trường.</p>
            </div>

            {errors.general && (
              <div className="auth-error-alert">{errors.general}</div>
            )}

            <form onSubmit={handleSubmit} className="auth-form-body">
              <Input
                label="Họ và tên của bạn hoặc Tổ chức"
                name="hoten"
                value={formData.hoten}
                onChange={handleChange}
                placeholder="Ví dụ: Nguyễn Văn An / Quỹ Thiện Tâm"
                error={errors.hoten}
                required
              />

              <div className="reg-two-cols">
                <Input
                  type="email"
                  label="Địa chỉ Email"
                  name="email"
                  value={formData.email}
                  onChange={handleChange}
                  placeholder="email@example.com"
                  error={errors.email}
                  required
                />
                <Input
                  label="Số điện thoại"
                  name="sdt"
                  value={formData.sdt}
                  onChange={handleChange}
                  placeholder="0905xxxxxx"
                  error={errors.sdt}
                  required
                />
              </div>

              <div className="reg-two-cols">
                <Input
                  type="password"
                  label="Mật khẩu"
                  name="matkhau"
                  value={formData.matkhau}
                  onChange={handleChange}
                  placeholder="Tối thiểu 6 ký tự"
                  error={errors.matkhau}
                  required
                />
                <Input
                  type="password"
                  label="Xác nhận mật khẩu"
                  name="xacnhanMatkhau"
                  value={formData.xacnhanMatkhau}
                  onChange={handleChange}
                  placeholder="Nhập lại mật khẩu"
                  error={errors.xacnhanMatkhau}
                  required
                />
              </div>

              <label className="reg-checkbox-wrap">
                <input
                  type="checkbox"
                  name="agreeTerms"
                  checked={formData.agreeTerms}
                  onChange={handleChange}
                />
                <span>
                  Tôi cam kết thông tin cung cấp là chính xác và đồng ý với{' '}
                  <strong>quy chế minh bạch tài trợ</strong> của trường.
                </span>
              </label>
              {errors.agreeTerms && <span className="reg-terms-err">{errors.agreeTerms}</span>}

              <Button
                type="submit"
                variant="primary"
                size="lg"
                fullWidth
                loading={loading}
              >
                <FiUserPlus /> Hoàn tất đăng ký tài khoản
              </Button>
            </form>

            <div className="auth-form-footer">
              Đã có tài khoản trên hệ thống?{' '}
              <Link to="/login" className="auth-link-strong">
                Đăng nhập ngay <FiArrowRight />
              </Link>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default Register;
