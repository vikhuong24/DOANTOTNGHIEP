import { useState } from 'react';
import Modal from '../../../../components/Modal/Modal';
import Button from '../../../../components/Button/Button';
import Input from '../../../../components/Input/Input';
import { draftCampaignContent } from '../../../../services/assistantService';
import { useNotification } from '../../../../components/Notification/Notification';
import {
  FiZap,
  FiCopy,
  FiCheck,
  FiAlertCircle,
  FiRefreshCw,
  FiChevronDown,
  FiChevronUp,
  FiInfo,
  FiArrowDownCircle,
} from 'react-icons/fi';

const AI_MODES = [
  {
    key: 'GENERATE',
    label: 'Tạo nội dung mới',
    desc: 'Mô tả ý tưởng hoặc mục đích chiến dịch để AI soạn bản thảo hoàn chỉnh.',
    yeuCauPlaceholder:
      'VD: Giúp tôi viết nội dung chiến dịch gây quỹ để khám thị lực và hỗ trợ điều trị các vấn đề về mắt cho học sinh của trường.',
  },
  {
    key: 'REWRITE',
    label: 'Viết lại nội dung',
    desc: 'Cung cấp nội dung hiện có và yêu cầu chỉnh sửa văn phong, cấu trúc.',
    yeuCauPlaceholder:
      'VD: Viết lại nội dung sao cho chuyên nghiệp, dễ hiểu và tạo được sự đồng cảm.',
  },
  {
    key: 'EXPAND',
    label: 'Mở rộng nội dung',
    desc: 'Phát triển thêm chi tiết, làm rõ mục đích và ý nghĩa từ nội dung hiện có.',
    yeuCauPlaceholder:
      'VD: Mở rộng nội dung, trình bày rõ hơn mục đích và ý nghĩa của chiến dịch.',
  },
];

const COMPLETENESS_BADGE = {
  DAY_DU: { label: 'Đầy đủ thông tin', className: 'ai-badge--success' },
  CAN_BO_SUNG: { label: 'Cần bổ sung', className: 'ai-badge--warning' },
  THIEU_THONG_TIN: { label: 'Thiếu thông tin', className: 'ai-badge--danger' },
};

const getAiErrorMessage = (err) => {
  if (!err) return 'Đã xảy ra lỗi không xác định. Vui lòng thử lại.';

  if (err.status === 401) {
    return err.message || 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.';
  }
  if (err.status === 403) {
    return 'Bạn không có quyền sử dụng trợ lý AI soạn thảo bài đăng (chỉ dành cho vai trò CANBO).';
  }
  if (err.status === 400) {
    if (err.errors && typeof err.errors === 'object') {
      const details = Object.values(err.errors).filter(Boolean).join('; ');
      if (details) return details;
    }
    return err.message || 'Dữ liệu yêu cầu chưa hợp lệ. Vui lòng kiểm tra lại.';
  }
  if (err.status === 429) {
    return err.message || 'Bạn đã gửi quá nhiều yêu cầu tới trợ lý AI. Vui lòng đợi một lát rồi thử lại.';
  }
  if (err.status === 502 || err.status === 503) {
    return err.message || 'Dịch vụ AI hiện đang quá tải hoặc tạm thời gián đoạn. Vui lòng thử lại sau.';
  }
  if (!err.status) {
    const rawMsg = String(err.message || '').toLowerCase();
    if (rawMsg.includes('timeout') || rawMsg.includes('exceeded')) {
      return 'Yêu cầu tới trợ lý AI quá thời gian chờ. Vui lòng thử lại.';
    }
    return 'Không thể kết nối đến máy chủ. Vui lòng kiểm tra kết nối mạng và thử lại.';
  }
  return err.message || 'Không thể xử lý yêu cầu AI lúc này. Vui lòng thử lại.';
};

const AiCampaignDraftModal = ({
  isOpen,
  onClose,
  currentFormTitle,
  currentFormContent,
  onApplyDraft,
}) => {
  const { addToast } = useNotification();

  const [cheDo, setCheDo] = useState('GENERATE');
  const [yeuCau, setYeuCau] = useState('');
  const [noiDungHienTai, setNoiDungHienTai] = useState('');
  const [chuDe, setChuDe] = useState('');
  const [hoanCanh, setHoanCanh] = useState('');
  const [mucTieuDuKien, setMucTieuDuKien] = useState('');
  const [thoiGianDuKien, setThoiGianDuKien] = useState('');
  const [yeuCauBoSung, setYeuCauBoSung] = useState('');
  const [showOptional, setShowOptional] = useState(false);

  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});

  const [draftResult, setDraftResult] = useState(null);
  const [editableTitle, setEditableTitle] = useState('');
  const [editableContent, setEditableContent] = useState('');
  const [copiedField, setCopiedField] = useState('');

  const activeMode = AI_MODES.find((m) => m.key === cheDo) || AI_MODES[0];
  const requiresCurrentContent = cheDo === 'REWRITE' || cheDo === 'EXPAND';

  const handleModeChange = (nextMode) => {
    if (loading) return;
    setCheDo(nextMode);
    setErrorMsg('');
    setFieldErrors({});
    if ((nextMode === 'REWRITE' || nextMode === 'EXPAND') && !noiDungHienTai.trim() && currentFormContent?.trim()) {
      setNoiDungHienTai(currentFormContent);
    }
  };

  const handleUseFormContent = () => {
    if (!currentFormContent?.trim()) {
      addToast('Biểu mẫu hiện chưa có nội dung để lấy vào.', 'info');
      return;
    }
    setNoiDungHienTai(currentFormContent);
    setFieldErrors((prev) => ({ ...prev, noiDungHienTai: '' }));
  };

  const validateRequest = () => {
    const errs = {};
    if (!yeuCau.trim()) {
      errs.yeuCau = 'Vui lòng nhập yêu cầu để AI hỗ trợ soạn thảo.';
    } else if (yeuCau.trim().length > 2000) {
      errs.yeuCau = 'Yêu cầu tối đa 2000 ký tự.';
    }

    if (requiresCurrentContent) {
      if (!noiDungHienTai.trim()) {
        errs.noiDungHienTai = `Vui lòng cung cấp nội dung hiện tại cho chế độ "${activeMode.label}".`;
      } else if (noiDungHienTai.trim().length > 10000) {
        errs.noiDungHienTai = 'Nội dung hiện tại tối đa 10000 ký tự.';
      }
    }

    if (chuDe.trim().length > 255) errs.chuDe = 'Chủ đề tối đa 255 ký tự.';
    if (hoanCanh.trim().length > 2000) errs.hoanCanh = 'Hoàn cảnh tối đa 2000 ký tự.';
    if (mucTieuDuKien.trim().length > 255) errs.mucTieuDuKien = 'Mục tiêu dự kiến tối đa 255 ký tự.';
    if (thoiGianDuKien.trim().length > 255) errs.thoiGianDuKien = 'Thời gian dự kiến tối đa 255 ký tự.';
    if (yeuCauBoSung.trim().length > 1000) errs.yeuCauBoSung = 'Yêu cầu bổ sung tối đa 1000 ký tự.';

    setFieldErrors(errs);
    return Object.keys(errs).length === 0;
  };

  const handleSubmit = async () => {
    if (loading) return;
    setErrorMsg('');

    if (!validateRequest()) {
      setErrorMsg('Vui lòng bổ sung đầy đủ thông tin bắt buộc trước khi gửi.');
      return;
    }

    try {
      setLoading(true);
      const payload = {
        cheDo,
        yeuCau,
        chuDe,
        hoanCanh,
        mucTieuDuKien,
        thoiGianDuKien,
        yeuCauBoSung,
      };
      if (requiresCurrentContent) {
        payload.noiDungHienTai = noiDungHienTai;
      }

      const data = await draftCampaignContent(payload);
      if (!data || (!data.tieuDeGoiY && !data.noiDungGoiY)) {
        setErrorMsg('AI chưa trả về nội dung gợi ý hợp lệ. Vui lòng thử lại.');
        return;
      }

      setDraftResult(data);
      setEditableTitle(data.tieuDeGoiY || '');
      setEditableContent(data.noiDungGoiY || '');
      addToast('AI đã tạo bản nháp gợi ý thành công!', 'success');
    } catch (err) {
      const msg = getAiErrorMessage(err);
      setErrorMsg(msg);
      addToast(msg, 'error');
    } finally {
      setLoading(false);
    }
  };

  const handleCopy = async (field, text) => {
    if (!text) return;
    try {
      await navigator.clipboard.writeText(text);
      setCopiedField(field);
      addToast('Đã sao chép vào bộ nhớ tạm', 'info');
      setTimeout(() => setCopiedField(''), 2000);
    } catch {
      addToast('Không thể sao chép tự động, vui lòng bôi đen và copy thủ công.', 'warning');
    }
  };

  const parseSuggestedGoal = (rawGoal) => {
    if (!rawGoal) return undefined;
    const digits = String(rawGoal).replace(/[^\d]/g, '');
    if (!digits) return undefined;
    const num = Number(digits);
    return Number.isFinite(num) && num >= 1000 ? num : undefined;
  };

  const handleApply = (mode) => {
    if (!draftResult) return;
    const applyTitle = mode === 'both' || mode === 'title';
    const applyContent = mode === 'both' || mode === 'content';

    if (applyTitle && !editableTitle.trim()) {
      addToast('Tiêu đề gợi ý đang trống.', 'warning');
      return;
    }
    if (applyContent && !editableContent.trim()) {
      addToast('Nội dung gợi ý đang trống.', 'warning');
      return;
    }

    const suggestedGoal = mode === 'both' ? parseSuggestedGoal(draftResult.mucTieuGoiY) : undefined;

    onApplyDraft({
      tieude: applyTitle ? editableTitle : undefined,
      noidung: applyContent ? editableContent : undefined,
      muctieu: suggestedGoal,
    });

    addToast('Đã áp dụng nội dung AI vào biểu mẫu tạo bài đăng!', 'success');
    onClose();
  };

  const completenessInfo =
    COMPLETENESS_BADGE[draftResult?.mucDoDayDu] || {
      label: draftResult?.mucDoDayDu || 'Đề xuất',
      className: 'ai-badge--warning',
    };

  return (
    <Modal
      isOpen={isOpen}
      onClose={loading ? undefined : onClose}
      closable={!loading}
      title="Trợ lý AI hỗ trợ soạn thảo bài đăng gây quỹ"
      size="lg"
      footer={
        <div className="ai-modal-footer">
          <Button variant="outline" onClick={onClose} disabled={loading}>
            Đóng
          </Button>
          <Button
            variant="primary"
            onClick={handleSubmit}
            loading={loading}
            disabled={loading}
          >
            <FiZap /> {loading ? 'AI đang xử lý...' : 'Tạo bản nháp AI'}
          </Button>
        </div>
      }
    >
      <div className="ai-modal-content">
        {/* Chọn chế độ */}
        <div className="ai-mode-tabs" role="tablist" aria-label="Chế độ soạn thảo AI">
          {AI_MODES.map((mode) => (
            <button
              key={mode.key}
              type="button"
              role="tab"
              aria-selected={cheDo === mode.key}
              disabled={loading}
              className={`ai-mode-tab ${cheDo === mode.key ? 'ai-mode-tab--active' : ''}`}
              onClick={() => handleModeChange(mode.key)}
            >
              {mode.label}
            </button>
          ))}
        </div>

        <div className="ai-hint-box">
          <FiInfo className="ai-hint-icon" />
          <span>{activeMode.desc}</span>
        </div>

        {/* Nội dung hiện tại (chỉ bắt buộc với REWRITE và EXPAND) */}
        {requiresCurrentContent && (
          <div className="ai-field-block">
            <div className="ai-field-header">
              <label className="input-label" htmlFor="ai-current-content">
                Nội dung bài đăng hiện tại <span className="input-required">*</span>
              </label>
              {currentFormContent?.trim() && (
                <button
                  type="button"
                  className="ai-link-btn"
                  onClick={handleUseFormContent}
                  disabled={loading}
                >
                  <FiArrowDownCircle /> Lấy từ biểu mẫu hiện tại
                </button>
              )}
            </div>
            <Input
              type="textarea"
              name="noiDungHienTai"
              rows={5}
              value={noiDungHienTai}
              disabled={loading}
              onChange={(e) => {
                setNoiDungHienTai(e.target.value);
                if (fieldErrors.noiDungHienTai) {
                  setFieldErrors((prev) => ({ ...prev, noiDungHienTai: '' }));
                }
              }}
              placeholder="Dán hoặc nhập nội dung bài đăng gốc cần viết lại hoặc mở rộng..."
              error={fieldErrors.noiDungHienTai}
            />
          </div>
        )}

        {/* Yêu cầu tự nhiên */}
        <Input
          type="textarea"
          name="yeuCau"
          label="Yêu cầu dành cho AI"
          required
          rows={3}
          value={yeuCau}
          disabled={loading}
          onChange={(e) => {
            setYeuCau(e.target.value);
            if (fieldErrors.yeuCau) {
              setFieldErrors((prev) => ({ ...prev, yeuCau: '' }));
            }
          }}
          placeholder={activeMode.yeuCauPlaceholder}
          error={fieldErrors.yeuCau}
        />

        {/* Thông tin bổ sung (không bắt buộc) */}
        <div className="ai-optional-section">
          <button
            type="button"
            className="ai-optional-toggle"
            onClick={() => setShowOptional((prev) => !prev)}
            disabled={loading}
          >
            <span>Thông tin bổ sung (không bắt buộc)</span>
            {showOptional ? <FiChevronUp /> : <FiChevronDown />}
          </button>

          {showOptional && (
            <div className="ai-optional-grid">
              <Input
                name="chuDe"
                label="Chủ đề chiến dịch"
                value={chuDe}
                disabled={loading}
                onChange={(e) => setChuDe(e.target.value)}
                placeholder={currentFormTitle || 'VD: Khám mắt miễn phí cho học sinh khiếm thị'}
                error={fieldErrors.chuDe}
              />
              <Input
                name="mucTieuDuKien"
                label="Mục tiêu dự kiến"
                value={mucTieuDuKien}
                disabled={loading}
                onChange={(e) => setMucTieuDuKien(e.target.value)}
                placeholder="VD: 50.000.000 VNĐ"
                error={fieldErrors.mucTieuDuKien}
              />
              <Input
                name="thoiGianDuKien"
                label="Thời gian dự kiến"
                value={thoiGianDuKien}
                disabled={loading}
                onChange={(e) => setThoiGianDuKien(e.target.value)}
                placeholder="VD: 30 ngày (từ 01/12 đến 31/12)"
                error={fieldErrors.thoiGianDuKien}
              />
              <Input
                name="yeuCauBoSung"
                label="Yêu cầu bổ sung"
                value={yeuCauBoSung}
                disabled={loading}
                onChange={(e) => setYeuCauBoSung(e.target.value)}
                placeholder="VD: Nhấn mạnh tính minh bạch sao kê 100%"
                error={fieldErrors.yeuCauBoSung}
              />
              <div className="ai-optional-full">
                <Input
                  type="textarea"
                  name="hoanCanh"
                  label="Hoàn cảnh / Lý do gây quỹ"
                  rows={2}
                  value={hoanCanh}
                  disabled={loading}
                  onChange={(e) => setHoanCanh(e.target.value)}
                  placeholder="Mô tả ngắn về hoàn cảnh học sinh hoặc lý do cần vận động..."
                  error={fieldErrors.hoanCanh}
                />
              </div>
            </div>
          )}
        </div>

        {/* Trạng thái đang xử lý */}
        {loading && (
          <div className="ai-status-box ai-status-box--loading">
            <span className="btn__spinner" />
            <span>Đang gửi yêu cầu và chờ AI soạn thảo nội dung...</span>
          </div>
        )}

        {/* Thông báo lỗi & nút thử lại */}
        {errorMsg && !loading && (
          <div className="ai-status-box ai-status-box--error" role="alert">
            <div className="ai-error-text">
              <FiAlertCircle />
              <span>{errorMsg}</span>
            </div>
            <Button variant="outline" size="sm" onClick={handleSubmit}>
              <FiRefreshCw /> Thử lại
            </Button>
          </div>
        )}

        {/* Kết quả AI trả về */}
        {draftResult && !loading && (
          <div className="ai-result-panel">
            <div className="ai-result-header">
              <h4>Bản nháp AI đề xuất</h4>
              {draftResult.mucDoDayDu && (
                <span className={`ai-badge ${completenessInfo.className}`}>
                  {completenessInfo.label}
                </span>
              )}
            </div>

            {draftResult.mucTieuGoiY && (
              <div className="ai-meta-line">
                <strong>Gợi ý mục tiêu:</strong> {draftResult.mucTieuGoiY}
              </div>
            )}

            {Array.isArray(draftResult.thongTinConThieu) && draftResult.thongTinConThieu.length > 0 && (
              <div className="ai-missing-box">
                <strong>Thông tin nên bổ sung thêm:</strong>
                <ul>
                  {draftResult.thongTinConThieu.map((item, idx) => (
                    <li key={idx}>{item}</li>
                  ))}
                </ul>
              </div>
            )}

            {draftResult.ghiChu && (
              <div className="ai-note-box">
                <FiInfo /> <span>{draftResult.ghiChu}</span>
              </div>
            )}

            <div className="ai-preview-field">
              <div className="ai-field-header">
                <label className="input-label" htmlFor="ai-suggested-title">
                  Tiêu đề đề xuất (có thể chỉnh sửa trước khi áp dụng)
                </label>
                <button
                  type="button"
                  className="ai-link-btn"
                  onClick={() => handleCopy('title', editableTitle)}
                >
                  {copiedField === 'title' ? <FiCheck /> : <FiCopy />}
                  {copiedField === 'title' ? 'Đã chép' : 'Sao chép tiêu đề'}
                </button>
              </div>
              <Input
                name="aiSuggestedTitle"
                id="ai-suggested-title"
                value={editableTitle}
                onChange={(e) => setEditableTitle(e.target.value)}
                placeholder="Tiêu đề AI đề xuất..."
              />
            </div>

            <div className="ai-preview-field">
              <div className="ai-field-header">
                <label className="input-label" htmlFor="ai-suggested-content">
                  Nội dung đề xuất (có thể chỉnh sửa trước khi áp dụng)
                </label>
                <button
                  type="button"
                  className="ai-link-btn"
                  onClick={() => handleCopy('content', editableContent)}
                >
                  {copiedField === 'content' ? <FiCheck /> : <FiCopy />}
                  {copiedField === 'content' ? 'Đã chép' : 'Sao chép nội dung'}
                </button>
              </div>
              <Input
                type="textarea"
                name="aiSuggestedContent"
                id="ai-suggested-content"
                rows={7}
                value={editableContent}
                onChange={(e) => setEditableContent(e.target.value)}
                placeholder="Nội dung AI đề xuất..."
              />
            </div>

            <div className="ai-apply-actions">
              <Button variant="primary" size="sm" onClick={() => handleApply('both')}>
                Áp dụng tiêu đề &amp; nội dung vào biểu mẫu
              </Button>
              <Button variant="outline" size="sm" onClick={() => handleApply('content')}>
                Chỉ áp dụng nội dung
              </Button>
              <Button variant="outline" size="sm" onClick={() => handleApply('title')}>
                Chỉ áp dụng tiêu đề
              </Button>
            </div>
          </div>
        )}
      </div>
    </Modal>
  );
};

export default AiCampaignDraftModal;
