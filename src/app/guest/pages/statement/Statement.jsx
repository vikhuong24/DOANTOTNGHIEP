// Statement: Bảng sao kê thu - chi minh bạch và minh chứng giải ngân công khai
// Kết nối API Backend Spring Boot:
// - Khoản thu: GET /guest/statements
// - Khoản chi & minh chứng: GET /guest/distributions (kèm fallback công khai từ GET /guest/campaigns/{id})
import { useState, useEffect, useCallback, useMemo } from 'react';
import { Link } from 'react-router-dom';
import {
  FiArrowDownLeft,
  FiArrowUpRight,
  FiShield,
  FiEye,
  FiFileText,
  FiImage,
  FiExternalLink,
  FiCalendar,
  FiUsers,
  FiInfo,
  FiX,
} from 'react-icons/fi';
import Loading from '../../../../components/Loading/Loading';
import EmptyState from '../../../../components/EmptyState/EmptyState';
import Pagination from '../../../../components/Pagination/Pagination';
import Tabs from '../../../../components/Tabs/Tabs';
import Modal from '../../../../components/Modal/Modal';
import Button from '../../../../components/Button/Button';
import Lightbox from '../../../../components/Lightbox/Lightbox';
import { getAllDonations } from '../../../../services/donationService';
import { getAllCampaigns } from '../../../../services/campaignService';
import { getPublicDistributions } from '../../../../services/distributionService';
import { formatCurrency } from '../../../../utils/formatCurrency';
import { formatDate } from '../../../../utils/formatDate';
import { DEFAULT_FALLBACK_IMAGE } from '../../../../utils/formatters';
import './Statement.css';

const RECONCILIATION_NOTE_REGEX = /(thực nhận|đối soát|khớp|đăng ký|sao kê)/i;
const PAGE_SIZE_OPTIONS = [10, 20, 50];
const DEFAULT_PAGE_SIZE = 10;

const EVIDENCE_TYPE_LABELS = {
  HOADON: 'Hóa đơn',
  HINHANH: 'Hình ảnh trao quà',
  CHUNGTU: 'Chứng từ / Biên bản',
  KHAC: 'Tài liệu khác',
};

const sanitizePublicNote = (note) => {
  if (!note || typeof note !== 'string') return '';
  const cleanedParts = note
    .split('|')
    .map((part) => part.trim())
    .filter((part) => part && !RECONCILIATION_NOTE_REGEX.test(part));
  return cleanedParts.join(' | ');
};

const isPdfUrl = (url) => typeof url === 'string' && url.toLowerCase().endsWith('.pdf');

const Statement = () => {
  const [activeTab, setActiveTab] = useState('income'); // 'income' | 'disbursement'
  const [campaigns, setCampaigns] = useState([]);
  const [campaignsLoaded, setCampaignsLoaded] = useState(false);

  // Khoản thu (Donations)
  const [donations, setDonations] = useState([]);
  const [incomeLoading, setIncomeLoading] = useState(true);
  const [incomeError, setIncomeError] = useState(null);
  const [incomePage, setIncomePage] = useState(1);
  const [incomePageSize, setIncomePageSize] = useState(DEFAULT_PAGE_SIZE);
  const [incomeTotalPages, setIncomeTotalPages] = useState(1);
  const [incomeTotalElements, setIncomeTotalElements] = useState(0);
  const [totalIncome, setTotalIncome] = useState(0);

  // Khoản chi & trao tặng (Disbursements)
  const [disbursements, setDisbursements] = useState([]);
  const [disbursementLoading, setDisbursementLoading] = useState(true);
  const [disbursementError, setDisbursementError] = useState(null);
  const [disbursementPage, setDisbursementPage] = useState(1);
  const [disbursementPageSize, setDisbursementPageSize] = useState(DEFAULT_PAGE_SIZE);
  const [disbursementTotalPages, setDisbursementTotalPages] = useState(1);
  const [disbursementTotalElements, setDisbursementTotalElements] = useState(0);
  const [totalDisbursed, setTotalDisbursed] = useState(0);
  const [totalEvidencesCount, setTotalEvidencesCount] = useState(0);
  const [disbursementSource, setDisbursementSource] = useState('api');

  // Bộ lọc dùng chung cho cả 2 tab
  const [selectedCampaign, setSelectedCampaign] = useState('');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');

  // Modal xem minh chứng công khai & chi tiết đợt chi
  const [selectedDisbursement, setSelectedDisbursement] = useState(null);
  const [evidenceFilter, setEvidenceFilter] = useState('ALL');
  const [lightboxOpen, setLightboxOpen] = useState(false);
  const [lightboxImages, setLightboxImages] = useState([]);
  const [lightboxIndex, setLightboxIndex] = useState(0);

  // 1. Tải danh mục các chiến dịch để đưa vào combobox lọc
  useEffect(() => {
    const fetchCampaigns = async () => {
      try {
        const res = await getAllCampaigns({ size: 100 });
        setCampaigns(res.items || res.data || []);
      } catch (err) {
        console.error('Lỗi khi tải danh sách chiến dịch cho bộ lọc sao kê:', err);
      } finally {
        setCampaignsLoaded(true);
      }
    };
    fetchCampaigns();
  }, []);

  // 2. Tải danh sách sao kê khoản thu từ Backend
  const fetchIncomeStatements = useCallback(async (campaignId, from, to, page, size) => {
    try {
      setIncomeLoading(true);
      setIncomeError(null);
      const res = await getAllDonations({
        maBaiTaiTro: campaignId ? Number(campaignId) : undefined,
        fromDate: from || undefined,
        toDate: to || undefined,
        page: page - 1,
        size,
      });

      const items = res.items || res.data || [];
      setDonations(items);
      setIncomeTotalPages(res.totalPages || 1);
      setIncomeTotalElements(res.totalElements ?? res.total ?? items.length);
      setTotalIncome(
        res.totalAmount !== null && res.totalAmount !== undefined
          ? Number(res.totalAmount)
          : items.reduce((sum, d) => sum + (d.soTienTt || 0), 0)
      );
    } catch (err) {
      console.error('Lỗi tải bảng sao kê khoản thu:', err);
      setIncomeError(err?.message || 'Không thể tải dữ liệu sao kê khoản thu từ máy chủ');
      setDonations([]);
      setIncomeTotalElements(0);
      setTotalIncome(0);
    } finally {
      setIncomeLoading(false);
    }
  }, []);

  // 3. Tải danh sách khoản chi / đợt trao tặng kèm minh chứng công khai
  const fetchDisbursementStatements = useCallback(
    async (campaignId, from, to, page, size, campaignList) => {
      try {
        setDisbursementLoading(true);
        setDisbursementError(null);
        const res = await getPublicDistributions({
          maBaiTaiTro: campaignId ? Number(campaignId) : undefined,
          fromDate: from || undefined,
          toDate: to || undefined,
          page: page - 1,
          size,
          campaigns: campaignList,
        });

        const items = res.items || res.data || [];
        setDisbursements(items);
        setDisbursementTotalPages(res.totalPages || 1);
        setDisbursementTotalElements(res.totalElements ?? res.total ?? items.length);
        setTotalDisbursed(
          res.totalAmount !== null && res.totalAmount !== undefined
            ? Number(res.totalAmount)
            : items.reduce((sum, d) => sum + (d.tongTien || 0), 0)
        );
        setTotalEvidencesCount(
          res.totalEvidences !== null && res.totalEvidences !== undefined
            ? Number(res.totalEvidences)
            : items.reduce((sum, item) => sum + (item.danhSachMinhChung?.length || 0), 0)
        );
        setDisbursementSource(res.source || 'api');
      } catch (err) {
        console.error('Lỗi tải bảng sao kê khoản chi:', err);
        setDisbursementError(
          err?.message || 'Không thể tải dữ liệu khoản chi & minh chứng từ máy chủ'
        );
        setDisbursements([]);
        setDisbursementTotalElements(0);
        setTotalDisbursed(0);
        setTotalEvidencesCount(0);
      } finally {
        setDisbursementLoading(false);
      }
    },
    []
  );

  useEffect(() => {
    fetchIncomeStatements(selectedCampaign, fromDate, toDate, incomePage, incomePageSize);
  }, [fetchIncomeStatements, selectedCampaign, fromDate, toDate, incomePage, incomePageSize]);

  useEffect(() => {
    if (!campaignsLoaded) return;
    fetchDisbursementStatements(
      selectedCampaign,
      fromDate,
      toDate,
      disbursementPage,
      disbursementPageSize,
      campaigns
    );
  }, [
    campaignsLoaded,
    campaigns,
    fetchDisbursementStatements,
    selectedCampaign,
    fromDate,
    toDate,
    disbursementPage,
    disbursementPageSize,
  ]);

  const handleResetFilters = () => {
    setSelectedCampaign('');
    setFromDate('');
    setToDate('');
    setIncomePage(1);
    setDisbursementPage(1);
  };

  const balanceAmount = totalIncome - totalDisbursed;
  const hasDateFilter = Boolean(fromDate || toDate);

  const tabs = [
    {
      value: 'income',
      label: 'Khoản nhận (Thu)',
      icon: <FiArrowDownLeft />,
      badge: incomeTotalElements,
    },
    {
      value: 'disbursement',
      label: 'Khoản chi & Trao tặng',
      icon: <FiArrowUpRight />,
      badge: disbursementTotalElements,
    },
  ];

  // Mở modal xem minh chứng công khai của một đợt chi
  const handleOpenEvidenceModal = (item) => {
    setSelectedDisbursement(item);
    setEvidenceFilter('ALL');
  };

  const modalEvidences = useMemo(() => {
    const list = selectedDisbursement?.danhSachMinhChung || [];
    if (evidenceFilter === 'ALL') return list;
    return list.filter(
      (ev) => String(ev.loaiTaiLieu || 'HINHANH').toUpperCase() === evidenceFilter
    );
  }, [selectedDisbursement, evidenceFilter]);

  const handleOpenLightbox = (imgUrl, evidenceList) => {
    const imgs = (evidenceList || [])
      .filter((ev) => ev.duongDanTep && !isPdfUrl(ev.duongDanTep))
      .map((ev) => ({
        src: ev.duongDanTep,
        alt: ev.moTa || 'Minh chứng giải ngân công khai',
      }));
    const idx = imgs.findIndex((img) => img.src === imgUrl);
    setLightboxImages(imgs.length ? imgs : [{ src: imgUrl, alt: 'Minh chứng công khai' }]);
    setLightboxIndex(idx >= 0 ? idx : 0);
    setLightboxOpen(true);
  };

  return (
    <div className="container statement-page">
      <div className="statement-header">
        <h1 className="statement-title">Bảng sao kê thu - chi công khai</h1>
        <p className="statement-desc">
          Toàn bộ các khoản tiếp nhận tài trợ và các đợt chi trao tặng kèm hóa đơn, hình ảnh minh chứng công khai tại Trường Phổ thông Chuyên biệt Nguyễn Đình Chiểu.
        </p>
      </div>

      {/* Filters Bar */}
      <div className="statement-filters">
        <div className="statement-filter-item">
          <label htmlFor="filter-campaign">Dự án gây quỹ</label>
          <select
            id="filter-campaign"
            value={selectedCampaign}
            onChange={(e) => {
              setSelectedCampaign(e.target.value);
              setIncomePage(1);
              setDisbursementPage(1);
            }}
          >
            <option value="">Tất cả các chương trình</option>
            {campaigns.map((c) => (
              <option key={c.maBaiTaiTro} value={c.maBaiTaiTro}>
                {c.tieuDe}
              </option>
            ))}
          </select>
        </div>

        <div className="statement-filter-item">
          <label htmlFor="filter-from">Từ ngày</label>
          <input
            id="filter-from"
            type="date"
            value={fromDate}
            onChange={(e) => {
              setFromDate(e.target.value);
              setIncomePage(1);
              setDisbursementPage(1);
            }}
          />
        </div>

        <div className="statement-filter-item">
          <label htmlFor="filter-to">Đến ngày</label>
          <input
            id="filter-to"
            type="date"
            value={toDate}
            onChange={(e) => {
              setToDate(e.target.value);
              setIncomePage(1);
              setDisbursementPage(1);
            }}
          />
        </div>

        {(selectedCampaign || fromDate || toDate) && (
          <button
            className="btn btn--outline btn--sm statement-clear-btn"
            onClick={handleResetFilters}
          >
            Xóa bộ lọc
          </button>
        )}
      </div>

      {/* 3 Thẻ tổng quan Thu - Chi - Số dư */}
      <div className="statement-summary-grid">
        <div className="statement-summary-card statement-summary-card--income">
          <div className="statement-summary-head">
            <span className="statement-summary-label">Tổng thu (Tiếp nhận)</span>
            <span className="statement-summary-icon statement-summary-icon--income">
              <FiArrowDownLeft size={18} />
            </span>
          </div>
          <div className="statement-summary-value statement-summary-value--income">
            {incomeLoading ? '...' : formatCurrency(totalIncome)}
          </div>
          <div className="statement-summary-sub">
            {incomeTotalElements} lượt đóng góp đã xác nhận vào quỹ
          </div>
        </div>

        <div className="statement-summary-card statement-summary-card--expense">
          <div className="statement-summary-head">
            <span className="statement-summary-label">Tổng chi &amp; Đã trao</span>
            <span className="statement-summary-icon statement-summary-icon--expense">
              <FiArrowUpRight size={18} />
            </span>
          </div>
          <div className="statement-summary-value statement-summary-value--expense">
            {disbursementLoading ? '...' : formatCurrency(totalDisbursed)}
          </div>
          <div className="statement-summary-sub">
            {disbursementTotalElements} đợt giải ngân • {totalEvidencesCount} tài liệu minh chứng
          </div>
        </div>

        <div className="statement-summary-card statement-summary-card--balance">
          <div className="statement-summary-head">
            <span className="statement-summary-label">
              {hasDateFilter ? 'Chênh lệch trong kỳ' : 'Số dư quỹ hiện còn'}
            </span>
            <span className="statement-summary-icon statement-summary-icon--balance">
              <FiShield size={18} />
            </span>
          </div>
          <div className="statement-summary-value statement-summary-value--balance">
            {incomeLoading || disbursementLoading
              ? '...'
              : formatCurrency(hasDateFilter ? balanceAmount : Math.max(0, balanceAmount))}
          </div>
          <div className="statement-summary-sub">
            {hasDateFilter
              ? 'Tổng thu trừ tổng chi theo khoảng ngày đã chọn'
              : 'Kinh phí sẵn sàng cho các đợt trao tặng tiếp theo'}
          </div>
        </div>
      </div>

      {/* Tabs chuyển đổi Khoản thu / Khoản chi */}
      <div className="statement-tabs-wrap">
        <Tabs tabs={tabs} active={activeTab} onChange={setActiveTab} />
      </div>

      {/* Tab 1: Khoản nhận (Thu) */}
      {activeTab === 'income' && (
        <div className="statement-table-card">
          {incomeLoading ? (
            <div className="statement-loading-wrap">
              <Loading type="skeleton" rows={6} />
            </div>
          ) : incomeError ? (
            <EmptyState
              title="Đã xảy ra lỗi khi tải sao kê khoản thu"
              description={incomeError}
              actionLabel="Thử lại"
              onAction={() =>
                fetchIncomeStatements(
                  selectedCampaign,
                  fromDate,
                  toDate,
                  incomePage,
                  incomePageSize
                )
              }
            />
          ) : donations.length === 0 ? (
            <EmptyState
              title="Không có bản ghi khoản thu nào"
              description="Không tìm thấy giao dịch quyên góp nào phù hợp với bộ lọc ngày hoặc dự án đã chọn."
              actionLabel={selectedCampaign || fromDate || toDate ? 'Xóa bộ lọc' : undefined}
              onAction={handleResetFilters}
            />
          ) : (
            <>
              <div className="statement-table-wrap">
                <table className="statement-table">
                  <thead>
                    <tr>
                      <th className="statement-col-stt">STT</th>
                      <th className="statement-col-date">Ngày tiếp nhận</th>
                      <th>Người ủng hộ</th>
                      <th className="statement-col-amount">Số tiền (VNĐ)</th>
                      <th>Chương trình / Dự án</th>
                      <th>Ghi chú</th>
                    </tr>
                  </thead>
                  <tbody>
                    {donations.map((don, idx) => (
                      <tr key={don.maTaiTro || idx}>
                        <td className="statement-cell-stt">
                          {(incomePage - 1) * incomePageSize + idx + 1}
                        </td>
                        <td>{don.ngayNhan ? formatDate(don.ngayNhan) : 'Mới đây'}</td>
                        <td className="font-semibold">
                          {don.tenHienThi || 'Nhà hảo tâm ẩn danh'}
                        </td>
                        <td className="statement-cell-amount statement-cell-amount--income">
                          +{formatCurrency(don.soTienTt || 0)}
                        </td>
                        <td>
                          {don.maBaiTaiTro ? (
                            <Link
                              to={`/campaigns/${don.maBaiTaiTro}`}
                              className="statement-campaign-link"
                            >
                              {don.tieuDeBaiTaiTro || `Dự án #${don.maBaiTaiTro}`}
                            </Link>
                          ) : (
                            don.tieuDeBaiTaiTro || 'Dự án toàn trường'
                          )}
                        </td>
                        <td className="statement-cell-note">
                          {sanitizePublicNote(don.ghiChu) || '—'}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              {/* Total Footer */}
              <div className="statement-table-footer">
                <span>
                  Tổng số lượt quyên góp: <strong>{incomeTotalElements} lượt</strong>
                </span>
                <div>
                  <span>Tổng thu: </span>
                  <span className="statement-total-val statement-total-val--income">
                    {formatCurrency(totalIncome)}
                  </span>
                </div>
              </div>

              {/* Pagination Bar */}
              <div className="statement-pagination-bar">
                <div className="statement-pagination-info">
                  <span>
                    Hiển thị{' '}
                    <strong>
                      {(incomePage - 1) * incomePageSize + 1}–
                      {Math.min(incomePage * incomePageSize, incomeTotalElements)}
                    </strong>{' '}
                    trên tổng <strong>{incomeTotalElements}</strong> bản ghi (Trang{' '}
                    <strong>{incomePage}</strong>/{incomeTotalPages})
                  </span>
                  <label className="statement-page-size">
                    <span>Hiển thị:</span>
                    <select
                      value={incomePageSize}
                      onChange={(e) => {
                        setIncomePageSize(Number(e.target.value));
                        setIncomePage(1);
                      }}
                    >
                      {PAGE_SIZE_OPTIONS.map((opt) => (
                        <option key={opt} value={opt}>
                          {opt} dòng/trang
                        </option>
                      ))}
                    </select>
                  </label>
                </div>

                {incomeTotalPages > 1 && (
                  <Pagination
                    page={incomePage}
                    totalPages={incomeTotalPages}
                    onChange={(page) => setIncomePage(page)}
                  />
                )}
              </div>
            </>
          )}
        </div>
      )}

      {/* Tab 2: Khoản chi & Trao tặng (Giải ngân & Minh chứng công khai) */}
      {activeTab === 'disbursement' && (
        <div className="statement-table-card">
          {disbursementSource === 'campaign_fallback' && !disbursementLoading && disbursements.length > 0 && (
            <div className="statement-fallback-notice">
              <FiInfo size={16} />
              <span>
                Đang hiển thị các đợt phân bổ và minh chứng công khai từ dữ liệu chiến dịch. Nhấn <strong>Xem minh chứng</strong> để kiểm tra hóa đơn, biên bản và hình ảnh trao tặng.
              </span>
            </div>
          )}

          {disbursementLoading ? (
            <div className="statement-loading-wrap">
              <Loading type="skeleton" rows={6} />
            </div>
          ) : disbursementError ? (
            <EmptyState
              title="Đã xảy ra lỗi khi tải sao kê khoản chi"
              description={disbursementError}
              actionLabel="Thử lại"
              onAction={() =>
                fetchDisbursementStatements(
                  selectedCampaign,
                  fromDate,
                  toDate,
                  disbursementPage,
                  disbursementPageSize,
                  campaigns
                )
              }
            />
          ) : disbursements.length === 0 ? (
            <EmptyState
              title="Chưa có khoản chi / trao tặng nào được công khai"
              description="Chưa có đợt giải ngân hoặc tài liệu minh chứng nào phù hợp với bộ lọc dự án hoặc khoảng ngày đã chọn."
              actionLabel={selectedCampaign || fromDate || toDate ? 'Xóa bộ lọc' : undefined}
              onAction={handleResetFilters}
            />
          ) : (
            <>
              <div className="statement-table-wrap">
                <table className="statement-table">
                  <thead>
                    <tr>
                      <th className="statement-col-stt">STT</th>
                      <th className="statement-col-date">Ngày trao</th>
                      <th>Đợt phân bổ / Nội dung trao tặng</th>
                      <th className="statement-col-amount">Số tiền chi (VNĐ)</th>
                      <th>Chương trình / Dự án</th>
                      <th className="statement-col-proof">Minh chứng công khai</th>
                    </tr>
                  </thead>
                  <tbody>
                    {disbursements.map((item, idx) => {
                      const evidences = item.danhSachMinhChung || [];
                      const previewImages = evidences
                        .filter((e) => e.duongDanTep && !isPdfUrl(e.duongDanTep))
                        .slice(0, 3);
                      const hasNumericBatchId =
                        item.maDotPhanBo !== null &&
                        item.maDotPhanBo !== undefined &&
                        /^\d+$/.test(String(item.maDotPhanBo));

                      return (
                        <tr key={item.maDotPhanBo || item.id || idx}>
                          <td className="statement-cell-stt">
                            {(disbursementPage - 1) * disbursementPageSize + idx + 1}
                          </td>
                          <td>
                            {item.ngayTrao ? formatDate(item.ngayTrao) : 'Đang cập nhật'}
                          </td>
                          <td>
                            <div className="statement-disb-title">
                              {hasNumericBatchId && (
                                <span className="statement-batch-code">
                                  #PB{item.maDotPhanBo}
                                </span>
                              )}
                              <span>{item.tenDot || 'Đợt phân bổ'}</span>
                            </div>
                            <div className="statement-disb-meta">
                              {item.soHocSinhNhan > 0 && (
                                <span className="statement-meta-chip">
                                  <FiUsers size={12} /> {item.soHocSinhNhan} học sinh nhận
                                </span>
                              )}
                              {item.tenCanBo && (
                                <span>Phụ trách: {item.tenCanBo}</span>
                              )}
                              {item.tenHieuTruong && (
                                <span>• Duyệt: {item.tenHieuTruong}</span>
                              )}
                            </div>
                          </td>
                          <td className="statement-cell-amount statement-cell-amount--expense">
                            {item.isPerBatchAmountUnavailable || item.tongTien === null ? (
                              <span
                                className="statement-amount-muted"
                                title={`Tổng giải ngân toàn dự án: ${formatCurrency(item.campaignTotalDisbursed || 0)}`}
                              >
                                Theo tổng dự án
                              </span>
                            ) : (
                              `-${formatCurrency(item.tongTien || 0)}`
                            )}
                          </td>
                          <td>
                            {item.maBaiTaiTro ? (
                              <Link
                                to={`/campaigns/${item.maBaiTaiTro}`}
                                className="statement-campaign-link"
                              >
                                {item.tieuDeBaiTaiTro || `Dự án #${item.maBaiTaiTro}`}
                              </Link>
                            ) : (
                              item.tieuDeBaiTaiTro || 'Dự án toàn trường'
                            )}
                          </td>
                          <td className="statement-cell-proof">
                            <div className="statement-proof-cell-wrap">
                              {previewImages.length > 0 && (
                                <div className="statement-proof-thumbs">
                                  {previewImages.map((img, i) => (
                                    <img
                                      key={img.maMinhChung || i}
                                      src={img.duongDanTep || DEFAULT_FALLBACK_IMAGE}
                                      alt={img.moTa || 'Minh chứng'}
                                      className="statement-proof-mini-thumb"
                                      onClick={() => handleOpenEvidenceModal(item)}
                                      onError={(e) => {
                                        e.currentTarget.onerror = null;
                                        e.currentTarget.src = DEFAULT_FALLBACK_IMAGE;
                                      }}
                                    />
                                  ))}
                                </div>
                              )}
                              <Button
                                size="sm"
                                variant={evidences.length > 0 ? 'outline' : 'ghost'}
                                onClick={() => handleOpenEvidenceModal(item)}
                                disabled={
                                  evidences.length === 0 &&
                                  (!item.chiTietPhanBo || item.chiTietPhanBo.length === 0)
                                }
                              >
                                <FiEye />{' '}
                                {evidences.length > 0
                                  ? `Xem minh chứng (${evidences.length})`
                                  : item.chiTietPhanBo?.length > 0
                                    ? 'Xem chi tiết'
                                    : 'Chưa có ảnh/HĐ'}
                              </Button>
                            </div>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>

              {/* Total Footer */}
              <div className="statement-table-footer">
                <span>
                  Tổng số đợt giải ngân:{' '}
                  <strong>{disbursementTotalElements} đợt</strong>
                </span>
                <div>
                  <span>Tổng chi: </span>
                  <span className="statement-total-val statement-total-val--expense">
                    {formatCurrency(totalDisbursed)}
                  </span>
                </div>
              </div>

              {/* Pagination Bar */}
              <div className="statement-pagination-bar">
                <div className="statement-pagination-info">
                  <span>
                    Hiển thị{' '}
                    <strong>
                      {(disbursementPage - 1) * disbursementPageSize + 1}–
                      {Math.min(
                        disbursementPage * disbursementPageSize,
                        disbursementTotalElements
                      )}
                    </strong>{' '}
                    trên tổng <strong>{disbursementTotalElements}</strong> đợt (Trang{' '}
                    <strong>{disbursementPage}</strong>/{disbursementTotalPages})
                  </span>
                  <label className="statement-page-size">
                    <span>Hiển thị:</span>
                    <select
                      value={disbursementPageSize}
                      onChange={(e) => {
                        setDisbursementPageSize(Number(e.target.value));
                        setDisbursementPage(1);
                      }}
                    >
                      {PAGE_SIZE_OPTIONS.map((opt) => (
                        <option key={opt} value={opt}>
                          {opt} dòng/trang
                        </option>
                      ))}
                    </select>
                  </label>
                </div>

                {disbursementTotalPages > 1 && (
                  <Pagination
                    page={disbursementPage}
                    totalPages={disbursementTotalPages}
                    onChange={(page) => setDisbursementPage(page)}
                  />
                )}
              </div>
            </>
          )}
        </div>
      )}

      {/* Modal Xem minh chứng công khai & chi tiết đợt chi */}
      <Modal
        isOpen={Boolean(selectedDisbursement)}
        onClose={() => setSelectedDisbursement(null)}
        title={`Minh chứng công khai — ${selectedDisbursement?.tenDot || 'Đợt trao tặng'}`}
        size="lg"
        footer={
          <div className="statement-modal-footer">
            {selectedDisbursement?.maBaiTaiTro && (
              <Link
                to={`/campaigns/${selectedDisbursement.maBaiTaiTro}`}
                className="btn btn--primary btn--sm"
              >
                <FiExternalLink /> Xem chiến dịch
              </Link>
            )}
            <Button
              variant="outline"
              size="sm"
              onClick={() => setSelectedDisbursement(null)}
            >
              <FiX /> Đóng
            </Button>
          </div>
        }
      >
        {selectedDisbursement && (
          <div className="statement-modal-body">
            {/* Thông tin tóm tắt đợt chi */}
            <div className="statement-modal-summary">
              <div className="statement-modal-summary-title">
                {selectedDisbursement.tieuDeBaiTaiTro || 'Chương trình tài trợ'}
              </div>
              <div className="statement-modal-summary-grid">
                <div>
                  <span className="statement-modal-label">
                    {selectedDisbursement.isPerBatchAmountUnavailable
                      ? 'Tổng giải ngân dự án'
                      : 'Số tiền giải ngân'}
                  </span>
                  <div className="statement-modal-val statement-modal-val--expense">
                    {formatCurrency(
                      selectedDisbursement.isPerBatchAmountUnavailable
                        ? selectedDisbursement.campaignTotalDisbursed || 0
                        : selectedDisbursement.tongTien || 0
                    )}
                  </div>
                </div>
                <div>
                  <span className="statement-modal-label">Ngày trao / cập nhật</span>
                  <div className="statement-modal-val">
                    {selectedDisbursement.ngayTrao
                      ? formatDate(selectedDisbursement.ngayTrao)
                      : 'Đang cập nhật'}
                  </div>
                </div>
                {selectedDisbursement.tenCanBo && (
                  <div>
                    <span className="statement-modal-label">Cán bộ phụ trách</span>
                    <div className="statement-modal-val">
                      {selectedDisbursement.tenCanBo}
                    </div>
                  </div>
                )}
                {selectedDisbursement.tenHieuTruong && (
                  <div>
                    <span className="statement-modal-label">Hiệu trưởng phê duyệt</span>
                    <div className="statement-modal-val">
                      {selectedDisbursement.tenHieuTruong}
                    </div>
                  </div>
                )}
              </div>
            </div>

            {/* Chi tiết danh sách trao tặng nếu API trả về */}
            {selectedDisbursement.chiTietPhanBo?.length > 0 && (
              <div className="statement-modal-section">
                <h4 className="statement-modal-section-title">
                  Chi tiết phân bổ ({selectedDisbursement.chiTietPhanBo.length} suất)
                </h4>
                <div className="statement-modal-detail-table-wrap">
                  <table className="statement-modal-detail-table">
                    <thead>
                      <tr>
                        <th>STT</th>
                        <th>Học sinh / Đối tượng</th>
                        <th>Lớp</th>
                        <th className="statement-col-amount">Số tiền</th>
                        <th>Ghi chú</th>
                      </tr>
                    </thead>
                    <tbody>
                      {selectedDisbursement.chiTietPhanBo.map((ct, idx) => (
                        <tr key={ct.maChiTietPhanBo || idx}>
                          <td>{idx + 1}</td>
                          <td className="font-semibold">
                            {ct.tenHocSinh || ct.nguoiNhan || `Học sinh #${ct.maHocSinh || idx + 1}`}
                          </td>
                          <td>{ct.lop || '—'}</td>
                          <td className="statement-cell-amount statement-cell-amount--expense">
                            {formatCurrency(ct.soTien || 0)}
                          </td>
                          <td>{ct.ghiChu || '—'}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {/* Thư viện tài liệu minh chứng công khai */}
            <div className="statement-modal-section">
              <div className="statement-modal-section-head">
                <h4 className="statement-modal-section-title">
                  Hồ sơ minh chứng công khai ({selectedDisbursement.danhSachMinhChung?.length || 0})
                </h4>

                {(selectedDisbursement.danhSachMinhChung?.length || 0) > 1 && (
                  <div className="statement-evidence-filter-pills">
                    {[
                      { value: 'ALL', label: 'Tất cả' },
                      { value: 'HOADON', label: 'Hóa đơn' },
                      { value: 'HINHANH', label: 'Hình ảnh' },
                      { value: 'CHUNGTU', label: 'Chứng từ' },
                    ].map((f) => (
                      <button
                        key={f.value}
                        type="button"
                        className={`statement-pill-btn ${
                          evidenceFilter === f.value ? 'statement-pill-btn--active' : ''
                        }`}
                        onClick={() => setEvidenceFilter(f.value)}
                      >
                        {f.label}
                      </button>
                    ))}
                  </div>
                )}
              </div>

              {modalEvidences.length === 0 ? (
                <EmptyState
                  icon={<FiImage size={36} />}
                  title="Chưa có minh chứng trong danh mục này"
                  description="Nhà trường sẽ cập nhật hóa đơn, biên bản bàn giao và hình ảnh trao tặng ngay khi hoàn tất đối chiếu."
                />
              ) : (
                <div className="statement-evidence-grid">
                  {modalEvidences.map((evi, idx) => {
                    const pdf = isPdfUrl(evi.duongDanTep);
                    const typeKey = String(evi.loaiTaiLieu || 'HINHANH').toUpperCase();
                    return (
                      <div key={evi.maMinhChung || idx} className="statement-evidence-card">
                        <div
                          className="statement-evidence-media"
                          onClick={() => {
                            if (pdf) {
                              window.open(evi.duongDanTep, '_blank', 'noopener,noreferrer');
                            } else {
                              handleOpenLightbox(evi.duongDanTep, modalEvidences);
                            }
                          }}
                        >
                          {pdf ? (
                            <div className="statement-evidence-pdf">
                              <FiFileText size={34} />
                              <span>Tài liệu PDF</span>
                            </div>
                          ) : (
                            <img
                              src={evi.duongDanTep || DEFAULT_FALLBACK_IMAGE}
                              alt={evi.moTa || 'Minh chứng công khai'}
                              onError={(e) => {
                                e.currentTarget.onerror = null;
                                e.currentTarget.src = DEFAULT_FALLBACK_IMAGE;
                              }}
                            />
                          )}
                        </div>

                        <div className="statement-evidence-body">
                          <div className="statement-evidence-top">
                            <span className="badge badge--primary statement-evidence-type">
                              {EVIDENCE_TYPE_LABELS[typeKey] || typeKey}
                            </span>
                            {evi.ngayTaiLen && (
                              <span className="statement-evidence-date">
                                <FiCalendar size={12} /> {formatDate(evi.ngayTaiLen)}
                              </span>
                            )}
                          </div>

                          <div className="statement-evidence-desc">
                            {evi.moTa || 'Tài liệu minh chứng giải ngân'}
                          </div>

                          {evi.tenDotPhanBo && (
                            <div className="statement-evidence-batch">
                              Đợt: {evi.tenDotPhanBo}
                            </div>
                          )}

                          <div className="statement-evidence-action">
                            {pdf ? (
                              <Button
                                size="sm"
                                variant="outline"
                                fullWidth
                                onClick={() =>
                                  window.open(evi.duongDanTep, '_blank', 'noopener,noreferrer')
                                }
                              >
                                <FiExternalLink /> Mở tài liệu PDF
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                variant="outline"
                                fullWidth
                                onClick={() =>
                                  handleOpenLightbox(evi.duongDanTep, modalEvidences)
                                }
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
          </div>
        )}
      </Modal>

      {/* Lightbox phóng to ảnh minh chứng */}
      {lightboxOpen && lightboxImages.length > 0 && (
        <Lightbox
          images={lightboxImages}
          initialIndex={lightboxIndex}
          onClose={() => setLightboxOpen(false)}
        />
      )}
    </div>
  );
};

export default Statement;
