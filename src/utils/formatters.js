// Re-export tất cả formatters và helper xử lý ảnh
export * from './formatCurrency';
export * from './formatDate';

const API_BASE = (import.meta.env.VITE_API_URL || 'http://localhost:8080/api').replace(/\/+$/, '');
export const DEFAULT_FALLBACK_IMAGE = `${API_BASE}/uploads/receipts/fa3f1640_minhchungmau.jpg`;

/**
 * Chuẩn hóa URL ảnh/tệp đính kèm:
 * - Đường dẫn /uploads/... từ Backend được nối với VITE_API_URL (http://localhost:8080/api/uploads/...)
 *   để lấy trực tiếp file thật đã upload trên Backend.
 * @param {string} url - Đường dẫn ảnh hoặc tệp
 * @param {string} fallback - Ảnh mặc định nếu url rỗng
 * @returns {string}
 */
export const formatImageUrl = (
  url,
  fallback = DEFAULT_FALLBACK_IMAGE
) => {
  if (!url || typeof url !== 'string' || !url.trim()) return fallback;
  const trimmed = url.trim();
  const lower = trimmed.toLowerCase();

  if (
    lower.startsWith('http://') ||
    lower.startsWith('https://') ||
    lower.startsWith('data:') ||
    lower.startsWith('blob:')
  ) {
    return trimmed;
  }

  // Đường dẫn biên lai cũ (chưa qua /uploads/) từ dữ liệu test trước đây
  if (lower.startsWith('receipts/') || lower.startsWith('/receipts/')) {
    return fallback || DEFAULT_FALLBACK_IMAGE;
  }

  // Mặc định: nối với API base URL (VD: http://localhost:8080/api/uploads/evidences/...)
  return `${API_BASE}${trimmed.startsWith('/') ? '' : '/'}${trimmed}`;
};