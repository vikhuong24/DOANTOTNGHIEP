import { showUnavailableImage } from '../../../../utils/imageFallback';
import { queueFiles, uploadBatch } from './evidenceBatch';
import ConfirmDisbursement from '../../../../components/Modal/ConfirmDisbursement';
// Trang Cập nhật tiến độ giải ngân & Upload minh chứng (Fundraiser)
// Kết nối trực tiếp API Backend Spring Boot:
// - GET /fundraiser/campaigns
// - GET /fundraiser/distributions & PUT /fundraiser/distributions/{id}/disburse
// - GET /fundraiser/evidences?madotphanbo=... & POST /fundraiser/evidences/upload (MultipartFile)
import { useCallback, useState, useEffect, useMemo, useRef } from 'react';
import { getFundraiserCampaigns, getAllCampaigns } from '../../../../services/campaignService';
import { getAllDistributions, disburseDistribution } from '../../../../services/distributionService';
import { getAllEvidences, uploadEvidences } from '../../../../services/evidenceService';
import Card from '../../../../components/Card/Card';
import Table from '../../../../components/Table/Table';
import Button from '../../../../components/Button/Button';
import Input from '../../../../components/Input/Input';
import ProgressBar from '../../../../components/ProgressBar/ProgressBar';
import Loading from '../../../../components/Loading/Loading';
import Modal from '../../../../components/Modal/Modal';
import Lightbox from '../../../../components/Lightbox/Lightbox';
import EmptyState from '../../../../components/EmptyState/EmptyState';
import { useNotification } from '../../../../components/Notification/Notification';
import { formatCurrency, formatDate, DEFAULT_FALLBACK_IMAGE } from '../../../../utils/formatters';
import {
  FiUpload,
  FiPlus,
  FiCheckCircle,
  FiFileText,
  FiImage,
  FiEye,
  FiClock,
  FiX,
  FiXCircle,
  FiExternalLink,
} from 'react-icons/fi';
import './DisbursementProgress.css';

const EVIDENCE_TYPES = [
  { value: 'HOADON', label: 'Hóa đơn' },
  { value: 'HINHANH', label: 'Hình ảnh' },
  { value: 'CHUNGTU', label: 'Chứng từ / Biên bản' },
  { value: 'KHAC', label: 'Tài liệu khác' },
];

function EvidenceThumbnail({ file }) {
  const image = useRef(null);
  useEffect(() => {
    if (!image.current) return;
    const url = URL.createObjectURL(file);
    image.current.src = url;
    return () => URL.revokeObjectURL(url);
  }, [file]);
  return file.type.startsWith('image/') ? <img ref={image} alt="" /> : <FiFileText size={28} />;
}

const DisbursementProgress = () => {
  const [confirmRow, setConfirmRow] = useState(null);
  const { addToast } = useNotification();

  const [loading, setLoading] = useState(true);
  const [campaigns, setCampaigns] = useState([]);
  const [distributions, setDistributions] = useState([]);
  const [evidencesByDist, setEvidencesByDist] = useState({});
  const [selectedCampaignId, setSelectedCampaignId] = useState('ALL');

  // Modal Upload chứng từ / Cập nhật giải ngân (chọn file)
  const [uploadModalOpen, setUploadModalOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [entries, setEntries] = useState([]);
  const [savedKeys, setSavedKeys] = useState([]);
  const savedCount = savedKeys.length;
  const [uploadForm, setUploadForm] = useState({
    madotphanbo: '',
    mota: '',
    markDisbursed: false,
  });

  // Modal Xem hóa đơn / tài liệu minh chứng theo mã đợt phân bổ
  const [viewModalOpen, setViewModalOpen] = useState(false);
  const [viewLoading, setViewLoading] = useState(false);
  const [viewingDistribution, setViewingDistribution] = useState(null);
  const [viewingEvidences, setViewingEvidences] = useState([]);

  // Lightbox phóng to ảnh minh chứng
  const [lightboxOpen, setLightboxOpen] = useState(false);
  const [lightboxImages, setLightboxImages] = useState([]);
  const [lightboxIndex, setLightboxIndex] = useState(0);

  const fetchData = useCallback(async () => {
    try {
      setLoading(true);
      const [campRes, distRes, eviRes] = await Promise.all([
        getFundraiserCampaigns().catch(() => getAllCampaigns({ size: 100 }).then((r) => r.data || [])),
        getAllDistributions().catch(() => ({ data: [] })),
        getAllEvidences().catch(() => ({ data: [] })),
      ]);

      const campList = Array.isArray(campRes) ? campRes : (campRes?.data || []);
      const distList = distRes?.data || [];
      const eviList = eviRes?.data || [];

      setCampaigns(campList);
      setDistributions(distList);

      // Nhóm minh chứng theo maDotPhanBo để hiển thị nhanh số lượng chứng từ trên bảng
      const grouped = {};
      eviList.forEach((ev) => {
        const distId = ev.maDotPhanBo || ev.madotphanbo;
        if (distId) {
          if (!grouped[distId]) grouped[distId] = [];
          grouped[distId].push(ev);
        }
      });
      setEvidencesByDist(grouped);
    } catch (err) {
      console.error('Lỗi tải dữ liệu giải ngân:', err);
      addToast('Không thể tải dữ liệu tiến độ giải ngân', 'error');
    } finally {
      setLoading(false);
    }
  }, [addToast]);

  useEffect(() => {
    fetchData();
  }, [fetchData]);

  // Lọc các đợt phân bổ theo chiến dịch đang chọn
  const filteredDistributions = useMemo(() => {
    if (selectedCampaignId === 'ALL') return distributions;
    return distributions.filter(
      (d) => Number(d.maBaiTaiTro || d.mabaitaitro) === Number(selectedCampaignId)
    );
  }, [distributions, selectedCampaignId]);

  const currentCampaign = campaigns.find(
    (c) => Number(c.maBaiTaiTro || c.id) === Number(selectedCampaignId)
  );

  // Tính toán KPI từ dữ liệu thực tế Backend
  const totalFund = useMemo(() => {
    if (selectedCampaignId === 'ALL') {
      return campaigns.reduce((sum, c) => sum + Number(c.tongTienDaNhan || c.tongtienDaNhan || 0), 0);
    }
    return Number(currentCampaign?.tongTienDaNhan || currentCampaign?.tongtienDaNhan || 0);
  }, [selectedCampaignId, campaigns, currentCampaign]);

  const totalDisbursed = useMemo(() => {
    return filteredDistributions
      .filter((d) => String(d.trangThai || d.trangthai || '').toUpperCase() === 'DATRAO')
      .reduce((sum, d) => sum + Number(d.tongTien || d.tongtien || 0), 0);
  }, [filteredDistributions]);

  const remainingFund = Math.max(0, totalFund - totalDisbursed);
  const disbursedPercent = totalFund > 0 ? Math.min(100, (totalDisbursed / totalFund) * 100) : 0;

  // Mở modal upload chứng từ (có thể truyền sẵn mã đợt phân bổ)
  const handleOpenUploadModal = (presetDistId = '') => {
    const defaultDistId =
      presetDistId ||
      (filteredDistributions[0]?.maDotPhanBo || filteredDistributions[0]?.id || '');

    setEntries([]);
    setSavedKeys([]);
    setUploadForm({
      madotphanbo: defaultDistId ? String(defaultDistId) : '',
      mota: '',
      markDisbursed: false,
    });
    setUploadModalOpen(true);
  };

  const handleFileSelect = (event) => {
    const { entries: next, errors } = queueFiles(entries, event.target.files);
    event.target.value = '';
    setEntries(next.filter(item => !savedKeys.includes(item.key)));
    if (errors.length) addToast('Tệp trống, sai định dạng hoặc quá 20 MB: ' + errors.join(', '), 'warning');
  };

  const closeUpload = () => {
    setUploadModalOpen(false);
    setEntries([]);
    if (savedCount) {
      fetchData();
      window.dispatchEvent(new CustomEvent('sidebar:refresh-badges'));
    }
  };

  const handleUploadSubmit = async (event) => {
    event.preventDefault();
    if (submitting || !entries.length) return;
    const campaign = selectedUploadDist?.maBaiTaiTro || selectedUploadDist?.mabaitaitro ||
      (selectedCampaignId !== 'ALL' ? Number(selectedCampaignId) : null);
    if (!selectedUploadDist && (!campaign || uploadForm.madotphanbo)) {
      addToast('Chọn một đợt phân bổ hoặc lọc theo chiến dịch trước khi tải lên.', 'warning');
      return;
    }
    setSubmitting(true);
    try {
      const failed = await uploadBatch(entries, {
        mabaitaitro: campaign,
        madotphanbo: selectedUploadDist ? Number(uploadForm.madotphanbo) : null,
        mota: uploadForm.mota,
      }, uploadEvidences);
      const count = savedCount + entries.length - failed.length;
      setEntries(failed);
      const failedKeys = new Set(failed.map(item => item.key));
      setSavedKeys([...savedKeys, ...entries.filter(item => !failedKeys.has(item.key)).map(item => item.key)]);
      if (failed.length) {
        setUploadForm(prev => ({ ...prev, markDisbursed: false }));
        addToast('Đã lưu ' + count + ' tệp. Còn ' + failed.length + ' tệp chưa tải xong.', 'warning');
        return;
      }
      setUploadModalOpen(false);
      addToast('Đã lưu ' + count + ' tệp minh chứng.', 'success');
      if (uploadForm.markDisbursed && canMarkDisbursed) setConfirmRow(selectedUploadDist);
      fetchData();
      window.dispatchEvent(new CustomEvent('sidebar:refresh-badges'));
    } finally {
      setSubmitting(false);
    }
  };

  // Mở modal xem toàn bộ hóa đơn & minh chứng từ bảng MINHCHUNG theo mã đợt phân bổ
  const handleViewEvidences = async (row) => {
    const distId = row.maDotPhanBo || row.id;
    setViewingDistribution(row);
    setViewingEvidences(evidencesByDist[distId] || []);
    setViewModalOpen(true);

    try {
      setViewLoading(true);
      const res = await getAllEvidences({ madotphanbo: distId });
      setViewingEvidences(res?.data || []);
    } catch (err) {
      addToast(err?.message || 'Không thể tải danh sách minh chứng của đợt phân bổ', 'error');
    } finally {
      setViewLoading(false);
    }
  };

  const handleOpenLightbox = (imgUrl) => {
    const imgs = viewingEvidences
      .filter((ev) => ev.duongDanTep && !ev.duongDanTep.toLowerCase().endsWith('.pdf'))
      .map((ev) => ({
        src: ev.duongDanTep,
        alt: ev.moTa || 'Minh chứng giải ngân',
      }));
    const idx = imgs.findIndex((i) => i.src === imgUrl);
    setLightboxImages(imgs.length ? imgs : [{ src: imgUrl, alt: 'Minh chứng' }]);
    setLightboxIndex(idx >= 0 ? idx : 0);
    setLightboxOpen(true);
  };

  const handleMarkDisbursed = async (row) => {
    const distId = row.maDotPhanBo || row.id;
    try {
      await disburseDistribution(distId);
      addToast(`Đã xác nhận giải ngân thành công đợt #PB${distId} (DATRAO)!`, 'success');
      fetchData();
    } catch (err) {
      addToast(err?.response?.data?.message || err?.message || 'Không thể cập nhật trạng thái giải ngân', 'error');
    }
  };

  const getStatusBadge = (status) => {
    const s = String(status || '').toUpperCase();
    if (s === 'DATRAO') {
      return (
        <span className="status-badge badge--approved status-badge--inline">
          <FiCheckCircle /> Đã giải ngân
        </span>
      );
    }
    if (s === 'DADUYET') {
      return (
        <span className="status-badge badge--primary status-badge--inline status-badge--approved-wait">
          <FiCheckCircle /> Đã duyệt (Chờ trao)
        </span>
      );
    }
    if (s === 'TUCHOI') {
      return (
        <span className="status-badge badge--rejected status-badge--inline">
          <FiXCircle /> Đã bị từ chối
        </span>
      );
    }
    return (
      <span className="status-badge badge--pending status-badge--inline">
        <FiClock /> Chờ Hiệu trưởng duyệt
      </span>
    );
  };

  const columns = [
    {
      key: 'maDotPhanBo',
      title: 'Mã đợt',
      width: '85px',
      render: (val, row) => `#PB${val || row.id}`,
    },
    {
      key: 'tenDot',
      title: 'Đợt phân bổ / Mục đích chi',
      render: (val, row) => (
        <div>
          <div className="font-semibold text-primary">{val || row.tendot}</div>
          <div className="text-muted text-sm">
            {row.tieuDeBaiTaiTro ? `Chiến dịch: ${row.tieuDeBaiTaiTro}` : ''}
            {row.tenCanBo ? ` • Lập bởi: ${row.tenCanBo}` : ''}
          </div>
        </div>
      ),
    },
    {
      key: 'tongTien',
      title: 'Số tiền phân bổ',
      width: '150px',
      align: 'right',
      render: (val, row) => (
        <span className="font-bold text-danger">-{formatCurrency(val ?? row.tongtien ?? 0)}</span>
      ),
    },
    {
      key: 'ngayTrao',
      title: 'Ngày trao',
      width: '120px',
      render: (val, row) => (val || row.ngaytrao ? formatDate(val || row.ngaytrao) : '—'),
    },
    {
      key: 'trangThai',
      title: 'Trạng thái',
      width: '155px',
      render: (val, row) => getStatusBadge(val || row.trangthai),
    },
    {
      key: 'evidences',
      title: 'Hóa đơn / Minh chứng',
      width: '210px',
      render: (_, row) => {
        const distId = row.maDotPhanBo || row.id;
        const count = (evidencesByDist[distId] || []).length;
        const isApproved = String(row.trangThai || '').toUpperCase() === 'DADUYET';
        return (
          <div className="evidence-actions-cell">
            <Button
              size="sm"
              variant="outline"
              onClick={() => handleViewEvidences(row)}
            >
              <FiEye /> Xem minh chứng ({count})
            </Button>
            {isApproved && (
              <Button
                size="sm"
                variant="primary"
                onClick={() => setConfirmRow(row)}
                title="Xác nhận đã trao quà/tiền (DADUYET → DATRAO)"
              >
                <FiCheckCircle /> Đã trao
              </Button>
            )}
          </div>
        );
      },
    },
  ];

  const selectedUploadDist = distributions.find(
    (d) => Number(d.maDotPhanBo || d.id) === Number(uploadForm.madotphanbo)
  );
  const canMarkDisbursed =
    selectedUploadDist && String(selectedUploadDist.trangThai || '').toUpperCase() === 'DADUYET';

  if (loading) return <Loading text="Đang tải dữ liệu tiến độ giải ngân..." />;

  return (
    <div className="disbursement-progress-page">
      <div className="page-header">
        <div>
          <h1 className="page-title">Tiến Độ Giải Ngân & Minh Chứng Hóa Đơn</h1>
          <p className="page-subtitle">
            Theo dõi các đợt phân bổ kinh phí, upload tệp hóa đơn/chứng từ từ máy và đối chiếu minh chứng theo từng đợt phân bổ.
          </p>
        </div>

        <div className="campaign-select-wrap">
          <label className="select-label">Lọc theo chiến dịch:</label>
          <select
            className="input-field select-campaign"
            value={selectedCampaignId}
            onChange={(e) => setSelectedCampaignId(e.target.value)}
          >
            <option value="ALL">Tất cả chiến dịch</option>
            {campaigns.map((c) => (
              <option key={c.maBaiTaiTro || c.id} value={c.maBaiTaiTro || c.id}>
                {c.tieuDe || c.tieude}
              </option>
            ))}
          </select>
        </div>
      </div>

      {/* Thẻ chỉ số giải ngân */}
      <div className="disbursement-stats-grid">
        <Card className="stat-box">
          <span className="stat-title">Tổng tiền quỹ đã tiếp nhận</span>
          <span className="stat-amount text-primary">{formatCurrency(totalFund)}</span>
          <span className="stat-sub">Từ các nhà hảo tâm đã xác nhận nhận tiền</span>
        </Card>

        <Card className="stat-box">
          <span className="stat-title">Đã giải ngân thực tế (DATRAO)</span>
          <span className="stat-amount text-danger">{formatCurrency(totalDisbursed)}</span>
          <span className="stat-sub">Tỉ lệ giải ngân: {disbursedPercent.toFixed(1)}%</span>
        </Card>

        <Card className="stat-box">
          <span className="stat-title">Số dư quỹ còn lại</span>
          <span className="stat-amount text-success">{formatCurrency(remainingFund)}</span>
          <span className="stat-sub">Sẵn sàng cho các đợt phân bổ tiếp theo</span>
        </Card>
      </div>

      <Card className="progress-overview-card">
        <div className="progress-header">
          <span className="font-semibold text-text">Tiến độ chi tiêu ngân sách gây quỹ</span>
          <span className="font-bold text-primary">{disbursedPercent.toFixed(1)}%</span>
        </div>
        <ProgressBar percent={disbursedPercent} showLabel={false} height={12} />
      </Card>

      {/* Bảng nhật ký các đợt giải ngân / phân bổ */}
      <Card
        title={
          <div className="card-title-flex">
            <span>Nhật ký các đợt phân bổ & giải ngân ({filteredDistributions.length})</span>
            <Button variant="primary" size="sm" onClick={() => handleOpenUploadModal()}>
              <FiPlus /> Upload hóa đơn / chứng từ giải ngân
            </Button>
          </div>
        }
        padding={false}
      >
        <Table
          columns={columns}
          data={filteredDistributions}
          rowKey="maDotPhanBo"
          emptyTitle="Chưa có đợt phân bổ giải ngân nào"
          emptyDescription="Chiến dịch này chưa có đợt phân bổ nào được tạo."
        />
      </Card>

      {/* Modal Upload chứng từ (CHỌN FILE TỪ THIẾT BỊ) */}
      <Modal
        isOpen={uploadModalOpen}
        onClose={closeUpload}
        closable={!submitting}
        title="Tải lên minh chứng và hóa đơn"
        size="md"
        footer={
          <div className="modal-buttons">
            <Button variant="outline" disabled={submitting} onClick={closeUpload}>
              Đóng
            </Button>
            <Button
              variant="primary"
              onClick={handleUploadSubmit}
              loading={submitting}
              disabled={!entries.length}
            >
              <FiUpload /> Tải lên {entries.length || ""} tệp
            </Button>
          </div>
        }
      >
        <form onSubmit={handleUploadSubmit} className="disburse-form">
          <div className="input-wrap">
            <label className="input-label">Chọn đợt phân bổ liên quan</label>
            <select
              className="input-field"
              disabled={submitting || savedCount > 0}
              value={uploadForm.madotphanbo}
              onChange={(e) => setUploadForm((p) => ({ ...p, madotphanbo: e.target.value, markDisbursed: false }))}
            >
              <option value="">-- Gắn vào chiến dịch chung (không chọn đợt cụ thể) --</option>
              {distributions.map((d) => (
                <option key={d.maDotPhanBo || d.id} value={d.maDotPhanBo || d.id}>
                  #PB{d.maDotPhanBo || d.id} - {d.tenDot || d.tendot} ({formatCurrency(d.tongTien || 0)})
                </option>
              ))}
            </select>
          </div>

          <div className="evidence-queue">
            <label className="input-label" htmlFor="evidence-files">Chọn ảnh và hóa đơn</label>
            <input id="evidence-files" type="file" multiple disabled={submitting}
              accept=".jpg,.jpeg,.png,.webp,.gif,.pdf" onChange={handleFileSelect} />
            <small>Chọn nhiều tệp cùng lúc hoặc thêm từng tệp. Tối đa 20 MB mỗi tệp. Nếu vượt 24 MB, hệ thống tự chia thành nhiều lượt gửi. Hãy kiểm tra loại tài liệu trước khi gửi.</small>
            {savedCount > 0 && <strong role="status">Đã lưu {savedCount} tệp. Chỉ các tệp bên dưới sẽ được gửi tiếp.</strong>}
            {entries.map(entry => (
              <div className="evidence-entry" key={entry.key}>
                <EvidenceThumbnail file={entry.file} />
                <div>
                  <strong>{entry.file.name}</strong>
                  <select className="input-field" aria-label={'Loại tài liệu của ' + entry.file.name}
                    value={entry.type} disabled={submitting}
                    onChange={e => setEntries(entries.map(item => item === entry ? { ...item, type: e.target.value } : item))}>
                    {EVIDENCE_TYPES.map(t => <option key={t.value} value={t.value}>{t.label}</option>)}
                  </select>
                  {entry.error && <small role="alert">{entry.error}</small>}
                </div>
                <button type="button" disabled={submitting} aria-label={'Bỏ ' + entry.file.name}
                  onClick={() => setEntries(entries.filter(item => item !== entry))}><FiX /></button>
              </div>
            ))}
          </div>

          <Input
            type="textarea"
            rows={3}
            label="Mô tả chứng từ"
            disabled={submitting}
            value={uploadForm.mota}
            onChange={(e) => setUploadForm((p) => ({ ...p, mota: e.target.value }))}
            placeholder="Ví dụ: Hóa đơn VAT mua thiết bị, Biên bản ký nhận học bổng đợt 1..."
          />

          {canMarkDisbursed && (
            <label className="upload-mark-disbursed">
              <input
                type="checkbox"
                disabled={submitting}
                checked={uploadForm.markDisbursed}
                onChange={(e) => setUploadForm((p) => ({ ...p, markDisbursed: e.target.checked }))}
              />
              <span>
                Mở hộp xác nhận đã trao cho đợt <strong>#PB{uploadForm.madotphanbo}</strong> sau khi tải đủ tệp
              </span>
            </label>
          )}
        </form>
      </Modal>

      {/* Modal Xem hóa đơn & tài liệu minh chứng từ bảng MINHCHUNG theo mã đợt phân bổ */}
      <Modal
        isOpen={viewModalOpen}
        onClose={() => setViewModalOpen(false)}
        title={`Minh chứng giải ngân — Đợt #PB${viewingDistribution?.maDotPhanBo || viewingDistribution?.id || ''}`}
        size="lg"
        footer={
          <div className="evidence-modal-footer">
            <Button
              variant="primary"
              size="sm"
              onClick={() => {
                const distId = viewingDistribution?.maDotPhanBo || viewingDistribution?.id;
                setViewModalOpen(false);
                handleOpenUploadModal(distId);
              }}
            >
              <FiPlus /> Tải thêm chứng từ cho đợt này
            </Button>
            <Button variant="outline" size="sm" onClick={() => setViewModalOpen(false)}>
              <FiX /> Đóng cửa sổ
            </Button>
          </div>
        }
      >
        {viewingDistribution && (
          <div className="evidence-modal-body">
            <div className="evidence-dist-summary">
              <div className="evidence-dist-title">
                {viewingDistribution.tenDot || viewingDistribution.tendot}
              </div>
              <div className="evidence-dist-meta">
                <span>Số tiền: <strong>{formatCurrency(viewingDistribution.tongTien ?? viewingDistribution.tongtien ?? 0)}</strong></span>
                <span>Ngày trao: <strong>{viewingDistribution.ngayTrao ? formatDate(viewingDistribution.ngayTrao) : '—'}</strong></span>
                <span>Trạng thái: <strong>{String(viewingDistribution.trangThai || '').toUpperCase()}</strong></span>
              </div>
            </div>

            {viewLoading ? (
              <Loading text="Đang tải danh sách minh chứng từ máy chủ..." />
            ) : viewingEvidences.length === 0 ? (
              <EmptyState
                icon={<FiImage size={40} />}
                title="Chưa có chứng từ minh chứng nào"
                description={`Đợt phân bổ #PB${viewingDistribution.maDotPhanBo || viewingDistribution.id} chưa có hóa đơn hoặc hình ảnh nào trong bảng MINHCHUNG.`}
              />
            ) : (
              <div className="evidence-cards-grid">
                {viewingEvidences.map((evi, idx) => {
                  const isPdf = evi.duongDanTep?.toLowerCase().endsWith('.pdf');
                  return (
                    <div
                      key={evi.maMinhChung || idx}
                      className="evidence-card"
                    >
                      <div
                        className="evidence-card-media"
                        onClick={() => {
                          if (isPdf) {
                            window.open(evi.duongDanTep, '_blank', 'noopener,noreferrer');
                          } else {
                            handleOpenLightbox(evi.duongDanTep);
                          }
                        }}
                      >
                        {isPdf ? (
                          <div className="evidence-card-pdf">
                            <FiFileText size={38} />
                            <div className="evidence-card-pdf-label">
                              Tài liệu PDF
                            </div>
                          </div>
                        ) : (
                          <img
                            src={evi.duongDanTep || DEFAULT_FALLBACK_IMAGE}
                            alt={evi.moTa || 'Minh chứng'}
                            onError={showUnavailableImage}
                          />
                        )}
                      </div>

                      <div className="evidence-card-body">
                        <div className="evidence-card-top">
                          <span className="badge badge--primary evidence-card-type">
                            {evi.loaiTaiLieu || 'HINHANH'}
                          </span>
                          {evi.ngayTaiLen && (
                            <span className="evidence-card-date">
                              {formatDate(evi.ngayTaiLen)}
                            </span>
                          )}
                        </div>
                        <div className="evidence-card-desc">
                          {evi.moTa || 'Tài liệu minh chứng'}
                        </div>
                        {evi.nguoiDang && (
                          <div className="evidence-card-author">
                            Đăng bởi: {evi.nguoiDang}
                          </div>
                        )}
                        <div className="evidence-card-action">
                          {isPdf ? (
                            <Button
                              size="sm"
                              variant="outline"
                              fullWidth
                              onClick={() => window.open(evi.duongDanTep, '_blank', 'noopener,noreferrer')}
                            >
                              <FiExternalLink /> Mở PDF
                            </Button>
                          ) : (
                            <Button
                              size="sm"
                              variant="outline"
                              fullWidth
                              onClick={() => handleOpenLightbox(evi.duongDanTep)}
                            >
                              <FiEye /> Phóng to ảnh
                            </Button>
                          )}
                        </div>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}
      </Modal>

      {/* Lightbox phóng to ảnh (có nút X và phím Esc để thoát) */}
      {lightboxOpen && lightboxImages.length > 0 && (
        <Lightbox
          images={lightboxImages}
          initialIndex={lightboxIndex}
          onClose={() => setLightboxOpen(false)}
        />
      )}
      <ConfirmDisbursement row={confirmRow} onClose={() => setConfirmRow(null)} onConfirm={handleMarkDisbursed} />
    </div>
  );
};

export default DisbursementProgress;