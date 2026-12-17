// Service quản lý đợt phân bổ học bổng / đồ dùng - Kết nối trực tiếp API Backend Spring Boot
import api, { unwrap, unwrapList } from './api';
import { getAllCampaigns, getCampaignById } from './campaignService';
import { DISTRIBUTION_STATUS } from '../utils/constants';
import { formatImageUrl } from '../utils/formatters';

/**
 * Chuẩn hóa đối tượng minh chứng đi kèm đợt phân bổ công khai
 */
const normalizePublicEvidence = (e) => {
  if (!e) return null;
  const id = e.maMinhChung || e.maminhchung || e.maMinhchung || e.id;
  const rawPath = e.duongDanTep || e.duongdantep || e.url || '';
  const resolvedUrl = formatImageUrl(rawPath, '');
  return {
    ...e,
    id,
    maMinhChung: id,
    maminhchung: id,
    loaiTaiLieu: e.loaiTaiLieu || e.loaitailieu || 'HINHANH',
    loaitailieu: e.loaiTaiLieu || e.loaitailieu || 'HINHANH',
    duongDanTep: resolvedUrl,
    duongdantep: resolvedUrl,
    moTa: e.moTa || e.mota || '',
    mota: e.moTa || e.mota || '',
    maBaiTaiTro: e.maBaiTaiTro || e.mabaitaitro,
    maDotPhanBo: e.maDotPhanBo || e.madotphanbo,
    tenDotPhanBo: e.tenDotPhanBo || '',
    nguoiDang: e.nguoiDang || '',
    ngayTaiLen: e.ngayTaiLen || e.ngaytailen,
  };
};

/**
 * Chuyển đổi ngày YYYY-MM-DD hoặc ISO sang LocalDateTime (YYYY-MM-DDTHH:mm:ss)
 */
const toLocalDateTime = (val) => {
  if (!val) return null;
  const s = String(val).trim();
  if (!s) return null;
  if (s.includes('T')) {
    return s.length === 16 ? `${s}:00` : s.slice(0, 19);
  }
  return `${s}T09:00:00`;
};

/**
 * Chuẩn hóa đối tượng đợt phân bổ
 */
const normalizeDistribution = (d) => {
  if (!d) return null;
  const id = d.madotphanbo || d.maDotPhanBo || d.id;
  const status = String(d.trangthai || d.trangThai || DISTRIBUTION_STATUS.CHODUYET).toUpperCase();
  const details = Array.isArray(d.chiTietPhanBo)
    ? d.chiTietPhanBo.map((ct) => ({
        ...ct,
        maChiTietPhanBo: ct.maChiTietPhanBo,
        maHocSinh: ct.maHocSinh,
        tenHocSinh: ct.tenHocSinh || '',
        lop: ct.lop || '',
        soTien: Number(ct.soTien ?? 0),
        nguoiNhan: ct.nguoiNhan || '',
        ngayNhan: ct.ngayNhan,
        ghiChu: ct.ghiChu || '',
      }))
    : [];

  const rawEvidences = d.danhSachMinhChung || d.minhChung || d.evidences || [];
  const evidences = Array.isArray(rawEvidences)
    ? rawEvidences.map(normalizePublicEvidence).filter(Boolean)
    : [];

  return {
    ...d,
    id,
    madotphanbo: id,
    maDotPhanBo: id,
    tendot: d.tendot || d.tenDot || d.tenDotPhanBo || '',
    tenDot: d.tenDot || d.tendot || d.tenDotPhanBo || '',
    mabaitaitro: d.mabaitaitro || d.maBaiTaiTro,
    maBaiTaiTro: d.mabaitaitro || d.maBaiTaiTro,
    tieuDeBaiTaiTro: d.tieuDeBaiTaiTro || '',
    tongtien: d.tongtien === null || d.tongTien === null ? null : Number(d.tongtien ?? d.tongTien ?? 0),
    tongTien: d.tongTien === null || d.tongtien === null ? null : Number(d.tongtien ?? d.tongTien ?? 0),
    trangthai: status,
    trangThai: status,
    status,
    ngaytrao: d.ngaytrao || d.ngayTrao,
    ngayTrao: d.ngaytrao || d.ngayTrao,
    tenCanBo: d.tenCanBo || '',
    tenHieuTruong: d.tenHieuTruong || '',
    soHocSinhNhan: Number(d.soHocSinhNhan ?? details.length ?? 0),
    chiTietPhanBo: details,
    danhSachMinhChung: evidences,
    isFallback: Boolean(d.isFallback),
    isPerBatchAmountUnavailable: Boolean(d.isPerBatchAmountUnavailable),
  };
};

/**
 * Kiểm tra một ngày (ISO / LocalDateTime) có nằm trong khoảng [fromDate, toDate] (YYYY-MM-DD) không
 */
const isWithinDateRange = (dateVal, fromDate, toDate) => {
  if (!fromDate && !toDate) return true;
  if (!dateVal) return false;
  const d = new Date(dateVal);
  if (Number.isNaN(d.getTime())) return false;
  if (fromDate) {
    const start = new Date(`${fromDate}T00:00:00`);
    if (d < start) return false;
  }
  if (toDate) {
    const end = new Date(`${toDate}T23:59:59.999`);
    if (d > end) return false;
  }
  return true;
};

/**
 * Fallback tổng hợp khoản chi & minh chứng công khai từ GET /guest/campaigns/{id}
 * Dùng khi Backend chưa triển khai endpoint GET /guest/distributions
 */
const buildFallbackPublicDistributions = async (params = {}) => {
  const campaignId = params.maBaiTaiTro ? Number(params.maBaiTaiTro) : null;
  const fromDate = params.fromDate || '';
  const toDate = params.toDate || '';
  const page = Math.max(0, Number(params.page ?? 0));
  const size = Math.max(1, Number(params.size ?? 10));

  let targetCampaigns = [];
  if (campaignId) {
    targetCampaigns = [{ maBaiTaiTro: campaignId }];
  } else if (Array.isArray(params.campaigns) && params.campaigns.length > 0) {
    targetCampaigns = params.campaigns;
  } else {
    const campRes = await getAllCampaigns({ size: 100 });
    targetCampaigns = campRes?.items || campRes?.data || [];
  }

  const detailResults = await Promise.allSettled(
    targetCampaigns
      .map((c) => c.maBaiTaiTro || c.id)
      .filter(Boolean)
      .map((id) => getCampaignById(id))
  );

  const rows = [];
  let totalCampaignDisbursed = 0;

  detailResults.forEach((result) => {
    if (result.status !== 'fulfilled' || !result.value) return;
    const detail = result.value;
    const disbursedAmount = Number(detail.tongTienDaPhanBo ?? detail.tongtiendaphanbo ?? 0);
    const evidences = (detail.danhSachMinhChung || [])
      .map(normalizePublicEvidence)
      .filter(Boolean);

    // 1. Nếu CampaignDetailResponse có sẵn danh sách đợt phân bổ (danhSachDotPhanBo / dotPhanBo)
    const embeddedBatches = detail.danhSachDotPhanBo || detail.dotPhanBo || detail.distributions;
    if (Array.isArray(embeddedBatches) && embeddedBatches.length > 0) {
      embeddedBatches.forEach((batch) => {
        const batchId = batch.maDotPhanBo || batch.madotphanbo || batch.id;
        const batchEvidences = evidences.filter(
          (e) => e.maDotPhanBo && Number(e.maDotPhanBo) === Number(batchId)
        );
        const batchDate =
          batch.ngayTrao ||
          batch.ngaytrao ||
          batchEvidences[0]?.ngayTaiLen ||
          detail.ngayKetThuc ||
          detail.ngayBatDau;

        if (fromDate || toDate) {
          const matchDate = isWithinDateRange(batchDate, fromDate, toDate);
          const matchEvi = batchEvidences.some((e) =>
            isWithinDateRange(e.ngayTaiLen, fromDate, toDate)
          );
          if (!matchDate && !matchEvi) return;
        }

        const amount = Number(batch.tongTien ?? batch.tongtien ?? 0);
        totalCampaignDisbursed += amount;

        rows.push(
          normalizeDistribution({
            ...batch,
            maBaiTaiTro: detail.maBaiTaiTro,
            tieuDeBaiTaiTro: detail.tieuDe || detail.tieude || '',
            tenDot: batch.tenDot || batch.tendot || `Đợt phân bổ #${batchId}`,
            tongTien: amount,
            ngayTrao: batchDate,
            trangThai: batch.trangThai || DISTRIBUTION_STATUS.DATRAO,
            tenCanBo: batch.tenCanBo || detail.tenCanBo || detail.tenCanBoPhuTrach || '',
            tenHieuTruong: batch.tenHieuTruong || detail.tenHieuTruongDuyet || '',
            danhSachMinhChung: batchEvidences,
            isFallback: false,
          })
        );
      });
      return;
    }

    if (disbursedAmount <= 0 && evidences.length === 0) return;

    // 2. Nhóm minh chứng theo maDotPhanBo / tenDotPhanBo để lấy đúng tên đợt từ DOTPHANBO
    const batchMap = new Map();
    const generalEvidences = [];

    evidences.forEach((evi) => {
      const batchKey = evi.maDotPhanBo
        ? `id-${evi.maDotPhanBo}`
        : evi.tenDotPhanBo
          ? `name-${evi.tenDotPhanBo}`
          : null;
      if (batchKey) {
        if (!batchMap.has(batchKey)) {
          batchMap.set(batchKey, {
            maDotPhanBo: evi.maDotPhanBo || null,
            tenDot: evi.tenDotPhanBo || `Đợt phân bổ #${evi.maDotPhanBo}`,
            evidences: [],
          });
        }
        batchMap.get(batchKey).evidences.push(evi);
      } else {
        generalEvidences.push(evi);
      }
    });

    const batches = Array.from(batchMap.values());

    if (batches.length === 1) {
      const onlyBatch = batches[0];
      const mergedEvidences = [...onlyBatch.evidences, ...generalEvidences];
      const datedEvidences = mergedEvidences
        .filter((e) => e.ngayTaiLen)
        .sort((a, b) => new Date(b.ngayTaiLen) - new Date(a.ngayTaiLen));
      const latestDate =
        datedEvidences[0]?.ngayTaiLen || detail.ngayKetThuc || detail.ngayBatDau || null;

      if (fromDate || toDate) {
        const matchMainDate = isWithinDateRange(latestDate, fromDate, toDate);
        const matchAnyEvidence = mergedEvidences.some((e) =>
          isWithinDateRange(e.ngayTaiLen, fromDate, toDate)
        );
        if (!matchMainDate && !matchAnyEvidence) return;
      }

      totalCampaignDisbursed += disbursedAmount;
      rows.push(
        normalizeDistribution({
          id: onlyBatch.maDotPhanBo || `camp-${detail.maBaiTaiTro}`,
          maDotPhanBo: onlyBatch.maDotPhanBo || `camp-${detail.maBaiTaiTro}`,
          tenDot: onlyBatch.tenDot,
          maBaiTaiTro: detail.maBaiTaiTro,
          tieuDeBaiTaiTro: detail.tieuDe || detail.tieude || '',
          tongTien: disbursedAmount,
          ngayTrao: latestDate,
          trangThai: DISTRIBUTION_STATUS.DATRAO,
          tenCanBo: detail.tenCanBo || detail.tenCanBoPhuTrach || '',
          tenHieuTruong: detail.tenHieuTruongDuyet || '',
          danhSachMinhChung: mergedEvidences,
          isFallback: true,
        })
      );
      return;
    }

    if (batches.length > 1) {
      let campaignIncluded = false;
      batches.forEach((batch, bIdx) => {
        const datedEvidences = batch.evidences
          .filter((e) => e.ngayTaiLen)
          .sort((a, b) => new Date(b.ngayTaiLen) - new Date(a.ngayTaiLen));
        const latestDate =
          datedEvidences[0]?.ngayTaiLen || detail.ngayKetThuc || detail.ngayBatDau || null;

        if (fromDate || toDate) {
          const matchMainDate = isWithinDateRange(latestDate, fromDate, toDate);
          const matchAnyEvidence = batch.evidences.some((e) =>
            isWithinDateRange(e.ngayTaiLen, fromDate, toDate)
          );
          if (!matchMainDate && !matchAnyEvidence) return;
        }

        campaignIncluded = true;
        rows.push(
          normalizeDistribution({
            id: batch.maDotPhanBo || `camp-${detail.maBaiTaiTro}-b${bIdx + 1}`,
            maDotPhanBo: batch.maDotPhanBo || `camp-${detail.maBaiTaiTro}-b${bIdx + 1}`,
            tenDot: batch.tenDot,
            maBaiTaiTro: detail.maBaiTaiTro,
            tieuDeBaiTaiTro: detail.tieuDe || detail.tieude || '',
            tongTien: null,
            campaignTotalDisbursed: disbursedAmount,
            isPerBatchAmountUnavailable: true,
            ngayTrao: latestDate,
            trangThai: DISTRIBUTION_STATUS.DATRAO,
            tenCanBo: detail.tenCanBo || detail.tenCanBoPhuTrach || '',
            tenHieuTruong: detail.tenHieuTruongDuyet || '',
            danhSachMinhChung: batch.evidences,
            isFallback: true,
          })
        );
      });

      if (campaignIncluded) {
        totalCampaignDisbursed += disbursedAmount;
      }
      return;
    }

    // 3. Trường hợp chiến dịch đã giải ngân nhưng minh chứng chưa gắn maDotPhanBo
    const datedEvidences = evidences
      .filter((e) => e.ngayTaiLen)
      .sort((a, b) => new Date(b.ngayTaiLen) - new Date(a.ngayTaiLen));
    const latestDate =
      datedEvidences[0]?.ngayTaiLen || detail.ngayKetThuc || detail.ngayBatDau || null;

    if (fromDate || toDate) {
      const matchMainDate = isWithinDateRange(latestDate, fromDate, toDate);
      const matchAnyEvidence = evidences.some((e) =>
        isWithinDateRange(e.ngayTaiLen, fromDate, toDate)
      );
      if (!matchMainDate && !matchAnyEvidence) return;
    }

    totalCampaignDisbursed += disbursedAmount;
    rows.push(
      normalizeDistribution({
        id: `camp-${detail.maBaiTaiTro}`,
        maDotPhanBo: `camp-${detail.maBaiTaiTro}`,
        tenDot: `Đợt phân bổ — ${detail.tieuDe || detail.tieude || `Dự án #${detail.maBaiTaiTro}`}`,
        maBaiTaiTro: detail.maBaiTaiTro,
        tieuDeBaiTaiTro: detail.tieuDe || detail.tieude || '',
        tongTien: disbursedAmount,
        ngayTrao: latestDate,
        trangThai: DISTRIBUTION_STATUS.DATRAO,
        tenCanBo: detail.tenCanBo || detail.tenCanBoPhuTrach || '',
        tenHieuTruong: detail.tenHieuTruongDuyet || '',
        danhSachMinhChung: evidences,
        isFallback: true,
      })
    );
  });

  rows.sort((a, b) => {
    const timeA = a.ngayTrao ? new Date(a.ngayTrao).getTime() : 0;
    const timeB = b.ngayTrao ? new Date(b.ngayTrao).getTime() : 0;
    return timeB - timeA;
  });

  const totalElements = rows.length;
  const totalPages = Math.max(1, Math.ceil(totalElements / size));
  const safePage = Math.min(page, totalPages - 1);
  const pagedRows = rows.slice(safePage * size, (safePage + 1) * size);
  const totalEvidences = rows.reduce(
    (sum, item) => sum + (item.danhSachMinhChung?.length || 0),
    0
  );

  return {
    data: pagedRows,
    items: pagedRows,
    total: totalElements,
    totalElements,
    totalPages,
    currentPage: safePage,
    totalAmount: totalCampaignDisbursed,
    totalEvidences,
    source: 'campaign_fallback',
  };
};

/**
 * Lấy danh sách công khai các khoản chi / đợt trao tặng kèm minh chứng
 * Ưu tiên gọi Endpoint công khai chuẩn: GET /guest/distributions
 * Nếu Backend chưa hỗ trợ endpoint này, tự động fallback tổng hợp từ GET /guest/campaigns/{id}
 * @param {object} params - { maBaiTaiTro, fromDate, toDate, page, size, campaigns }
 */
export const getPublicDistributions = async (params = {}) => {
  const page = Math.max(0, Number(params.page ?? 0));
  const size = Math.max(1, Number(params.size ?? 10));

  try {
    const res = await api.get('/guest/distributions', {
      params: {
        maBaiTaiTro: params.maBaiTaiTro || undefined,
        fromDate: params.fromDate || undefined,
        toDate: params.toDate || undefined,
        page,
        size,
      },
      skipAuthRedirect: true,
    });

    const pageData = unwrap(res);
    const rawList = unwrapList(res);
    const enriched = rawList.map((item) =>
      normalizeDistribution({
        trangThai: DISTRIBUTION_STATUS.DATRAO,
        ...item,
      })
    );

    const isServerPaginated =
      pageData && !Array.isArray(pageData) && pageData.totalPages !== undefined;

    const totalElements = isServerPaginated
      ? Number(pageData.totalElements ?? enriched.length)
      : enriched.length;
    const totalPages = isServerPaginated
      ? Math.max(1, Number(pageData.totalPages ?? 1))
      : Math.max(1, Math.ceil(totalElements / size));
    const safePage = isServerPaginated
      ? Number(pageData.currentPage ?? page)
      : Math.min(page, totalPages - 1);
    const pagedItems = isServerPaginated
      ? enriched
      : enriched.slice(safePage * size, (safePage + 1) * size);

    const totalAmount =
      pageData?.totalAmount !== null && pageData?.totalAmount !== undefined
        ? Number(pageData.totalAmount)
        : enriched.reduce((sum, d) => sum + (d.tongTien || 0), 0);

    const totalEvidences =
      pageData?.totalEvidences !== null && pageData?.totalEvidences !== undefined
        ? Number(pageData.totalEvidences)
        : enriched.reduce((sum, d) => sum + (d.danhSachMinhChung?.length || 0), 0);

    return {
      data: pagedItems,
      items: pagedItems,
      total: totalElements,
      totalElements,
      totalPages,
      currentPage: safePage,
      totalAmount,
      totalEvidences,
      source: 'api',
    };
  } catch (err) {
    const status = err?.status;
    // Nếu endpoint /guest/distributions chưa tồn tại hoặc chưa mở công khai trên BE -> fallback
    if (status === 404 || status === 405 || status === 401 || status === 403 || status === 500) {
      return buildFallbackPublicDistributions(params);
    }
    console.error('Lỗi khi lấy sao kê khoản chi công khai:', err);
    throw err;
  }
};

export const getGuestDisbursements = getPublicDistributions;

/**
 * Lấy danh sách các đợt phân bổ
 */
export const getAllDistributions = async (params = {}) => {
  try {
    const res = await api.get('/fundraiser/distributions', { params });
    const list = unwrapList(res);
    const enriched = list.map(normalizeDistribution);
    return { data: enriched, items: enriched, total: enriched.length };
  } catch (err) {
    console.error('Lỗi khi lấy danh sách đợt phân bổ:', err);
    throw err;
  }
};

export const getDistributions = getAllDistributions;

/**
 * Lấy chi tiết đợt phân bổ kèm danh sách học sinh nhận
 */
export const getDistributionById = async (id) => {
  const res = await api.get(`/fundraiser/distributions/${id}`);
  return normalizeDistribution(unwrap(res));
};

/**
 * Phụ huynh xem lịch sử phân bổ nhận quà của con em
 */
export const getDistributionsByStudent = async (mahocsinh) => {
  const res = await api.get(`/parent/students/${mahocsinh}/history`);
  return unwrapList(res);
};

/**
 * Cán bộ tạo đợt phân bổ mới
 * Endpoint: POST /fundraiser/distributions
 * Payload (CreateDistributionRequest): { maBaiTaiTro, tenDot, ngayTrao, chiTietPhanBo: [{ maHocSinh, soTien, nguoiNhan, ghiChu }] }
 */
export const createDistribution = async (data) => {
  const payload = {
    maBaiTaiTro: Number(data.maBaiTaiTro || data.mabaitaitro),
    tenDot: String(data.tenDot || data.tendot || '').trim(),
    ngayTrao: toLocalDateTime(data.ngayTrao || data.ngaytrao),
    chiTietPhanBo: (data.chiTietPhanBo || []).map((item) => ({
      maHocSinh: Number(item.maHocSinh),
      soTien: Number(item.soTien),
      nguoiNhan: item.nguoiNhan ? String(item.nguoiNhan).trim() : null,
      ghiChu: item.ghiChu ? String(item.ghiChu).trim() : null,
    })),
  };
  const res = await api.post('/fundraiser/distributions', payload);
  return normalizeDistribution(unwrap(res));
};

/**
 * Cán bộ xác nhận đã hoàn tất giải ngân / trao quà (DADUYET -> DATRAO)
 * Endpoint: PUT /fundraiser/distributions/{id}/disburse
 */
export const disburseDistribution = async (id) => {
  const res = await api.put(`/fundraiser/distributions/${id}/disburse`);
  return normalizeDistribution(unwrap(res));
};

/**
 * Hiệu trưởng lấy các đợt phân bổ chờ duyệt
 */
export const getPendingDistributions = async () => {
  const res = await api.get('/principal/approvals/distributions');
  const list = unwrapList(res);
  return list.map(normalizeDistribution);
};

/**
 * Hiệu trưởng phê duyệt hoặc từ chối đợt phân bổ
 */
export const approveDistribution = async (id, approved = true, reason = '') => {
  const payload = {
    trangThai: approved ? 'DADUYET' : 'TUCHOI',
    lyDo: reason,
  };
  const res = await api.put(`/principal/approvals/distributions/${id}`, payload);
  return normalizeDistribution(unwrap(res));
};
