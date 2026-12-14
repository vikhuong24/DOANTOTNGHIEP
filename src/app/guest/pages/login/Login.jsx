// Trang Đăng Nhập Duy Nhất Của Hệ Thống Gây Quỹ Trường Chuyên Biệt Nguyễn Đình Chiểu Đà Nẵng
import { useState, useEffect } from 'react';
import { useNavigate, useLocation, Link } from 'react-router-dom';
import { useAuth } from '../../../../contexts/AuthContext';
import { useNotification } from '../../../../components/Notification/Notification';
import Input from '../../../../components/Input/Input';
import Button from '../../../../components/Button/Button';
import {
  FiHeart, FiFileText, FiCheckCircle, FiShield, FiUsers, FiLock, FiArrowLeft, FiArrowRight,
} from 'react-icons/fi';
import './Login.css';

const Login = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const { login, isAuthenticated, user: currentUser } = useAuth();
  const { addToast } = useNotification();

  const [formData, setFormData] = useState({
    username: '',
    password: '',
  });
  const [loading, setLoading] = useState(false);
  const [errors, setErrors] = useState({});

  useEffect(() => {
    if (isAuthenticated && currentUser) {
      const code = (currentUser.maVaiTro || currentUser.role || currentUser.vaiTro || '').toUpperCase();
      if (code === 'ADMIN') {
        navigate('/admin/user-management', { replace: true });
      } else if (code === 'HIEUTRUONG' || code === 'HT') {
        navigate('/principal/campaign-approval', { replace: true });
      } else if (code === 'CANBO' || code === 'CBQL' || code === 'FUNDRAISER') {
        navigate('/fundraiser/campaign-update', { replace: true });
      } else if (code === 'PHUHUYNH' || code === 'PH' || code === 'PARENT') {
        navigate('/parent/student-support-history', { replace: true });
      } else {
        navigate('/campaigns', { replace: true });
      }
    }
  }, [isAuthenticated, currentUser, navigate]);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
    if (errors[name] || errors.general) {
      setErrors((prev) => ({ ...prev, [name]: '', general: '' }));
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    const newErrors = {};
    if (!formData.username.trim()) newErrors.username = 'Vui lòng nhập tên đăng nhập hoặc email';
    if (!formData.password) newErrors.password = 'Vui lòng nhập mật khẩu';

    if (Object.keys(newErrors).length > 0) {
      setErrors(newErrors);
      return;
    }

    try {
      setLoading(true);
      const user = await login(formData.username, formData.password);
      const roleCode = (user.maVaiTro || user.role || user.vaiTro || '').toUpperCase();
      addToast(`Đăng nhập thành công! Chào mừng ${user.hoten || user.name || user.email}`, 'success');

      const targetFrom = location.state?.from?.pathname;

      if (roleCode === 'ADMIN') {
        navigate(targetFrom?.startsWith('/admin') ? targetFrom : '/admin/user-management', { replace: true });
      } else if (roleCode === 'HIEUTRUONG' || roleCode === 'HT') {
        navigate(targetFrom?.startsWith('/principal') ? targetFrom : '/principal/campaign-approval', { replace: true });
      } else if (roleCode === 'CANBO' || roleCode === 'CBQL' || roleCode === 'FUNDRAISER') {
        navigate(targetFrom?.startsWith('/fundraiser') ? targetFrom : '/fundraiser/campaign-update', { replace: true });
      } else if (roleCode === 'PHUHUYNH' || roleCode === 'PH' || roleCode === 'PARENT') {
        navigate(targetFrom?.startsWith('/parent') ? targetFrom : '/parent/student-support-history', { replace: true });
      } else {
        navigate(targetFrom?.startsWith('/donor') ? targetFrom : (targetFrom || '/campaigns'), { replace: true });
      }
    } catch (err) {
      const errorMsg = err?.message || 'Đăng nhập không thành công, vui lòng kiểm tra lại tài khoản và mật khẩu';
      setErrors((prev) => ({ ...prev, general: errorMsg }));
      addToast(errorMsg, 'error');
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
            <Link to="/statement" className="auth-sub-link">Sao kê công khai</Link>
            <Link to="/campaigns" className="auth-home-btn">
              <FiArrowLeft /> Trang chủ
            </Link>
          </div>
        </div>

        <div className="auth-split-grid">
          {/* Cột trái: Giới thiệu */}
          <div className="auth-info-panel">
            <h1 className="auth-info-title">
              Kết nối tấm lòng vàng, <span className="auth-accent">chắp cánh tương lai</span>
            </h1>
            <p className="auth-info-desc">
              Nền tảng gây quỹ giáo dục dành riêng cho học sinh khiếm thị, khiếm thính và đa tật tại Đà Nẵng với quy trình minh bạch khép kín.
            </p>

            <div className="auth-feature-grid">
              <div className="auth-feature-card">
                <span className="auth-feature-icon auth-feature-icon--indigo"><FiFileText /></span>
                <div>
                  <div className="auth-feature-title">Sao kê 100%</div>
                  <div className="auth-feature-sub">Công khai từng khoản thu chi theo thời gian thực</div>
                </div>
              </div>

              <div className="auth-feature-card">
                <span className="auth-feature-icon auth-feature-icon--teal"><FiCheckCircle /></span>
                <div>
                  <div className="auth-feature-title">Phê duyệt 2 cấp</div>
                  <div className="auth-feature-sub">Cán bộ quỹ & Hiệu trưởng kiểm duyệt chặt chẽ</div>
                </div>
              </div>

              <div className="auth-feature-card">
                <span className="auth-feature-icon auth-feature-icon--amber"><FiShield /></span>
                <div>
                  <div className="auth-feature-title">Phụ huynh đối soát</div>
                  <div className="auth-feature-sub">Xác nhận minh chứng trao học bổng & hiện vật</div>
                </div>
              </div>

              <div className="auth-feature-card">
                <span className="auth-feature-icon auth-feature-icon--indigo"><FiUsers /></span>
                <div>
                  <div className="auth-feature-title">5 phân hệ kết nối</div>
                  <div className="auth-feature-sub">Nhà hảo tâm, Phụ huynh, Cán bộ, Hiệu trưởng, Admin</div>
                </div>
              </div>
            </div>

            <Link to="/statement" className="auth-info-cta">
              Kiểm tra sao kê quỹ trường ngay <FiArrowRight />
            </Link>
          </div>

          {/* Cột phải: Form Đăng nhập */}
          <div className="auth-form-card">
            <div className="auth-form-header">
              <h2>Đăng Nhập Tài Khoản</h2>
              <p>Sử dụng Email hoặc Tên đăng nhập để hệ thống tự động điều hướng về phân hệ của bạn.</p>
            </div>

            {errors.general && (
              <div className="auth-error-alert">{errors.general}</div>
            )}

            <form onSubmit={handleSubmit} className="auth-form-body">
              <Input
                label="Tên đăng nhập hoặc Email"
                name="username"
                value={formData.username}
                onChange={handleChange}
                placeholder="VD: email@example.com hoặc tendangnhap"
                error={errors.username}
                required
              />

              <Input
                type="password"
                label="Mật khẩu"
                name="password"
                value={formData.password}
                onChange={handleChange}
                placeholder="Nhập mật khẩu"
                error={errors.password}
                required
              />

              <Button
                type="submit"
                variant="primary"
                size="lg"
                fullWidth
                loading={loading}
              >
                <FiLock /> Đăng nhập hệ thống
              </Button>
            </form>

            <div className="auth-form-footer">
              Bạn là Nhà hảo tâm mới chưa có tài khoản?{' '}
              <Link to="/register" className="auth-link-strong">Đăng ký ngay</Link>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default Login;
