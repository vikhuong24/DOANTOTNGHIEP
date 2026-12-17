// Service AI Assistant / Chatbot tư vấn và hỗ trợ tự động các tác nhân
import api, { unwrap } from './api';

export const ALLOWED_AI_CHAT_ROLES = ['NHATAITRO', 'PHUHUYNH', 'CANBO'];

/**
 * Gửi câu hỏi tới Trợ lý AI Chat của Backend (Stateless)
 * Endpoint: POST /api/ai/chat
 * Chỉ dành cho NHATAITRO, PHUHUYNH, CANBO
 * @param {Object} params
 * @param {string} params.tinNhan - Câu hỏi hiện tại (tối đa 1000 ký tự)
 * @param {Array<{nguoiGui: string, noiDung: string}>} params.lichSuGanNhat - Tối đa 6 lượt gần nhất
 * @returns {Promise<{traLoi: string, thoiGian: string, goiYTiepTheo: string[]}>}
 */
export const sendAiChatMessage = async ({ tinNhan, lichSuGanNhat = [] } = {}) => {
  const trimmedMessage = String(tinNhan || '').trim();
  if (!trimmedMessage) {
    throw { status: 400, message: 'Vui lòng nhập nội dung câu hỏi.' };
  }
  if (trimmedMessage.length > 1000) {
    throw { status: 400, message: 'Tin nhắn tối đa 1000 ký tự.' };
  }

  const sanitizedHistory = Array.isArray(lichSuGanNhat)
    ? lichSuGanNhat
        .filter((item) => item && item.noiDung && String(item.noiDung).trim())
        .slice(-6)
        .map((item) => ({
          nguoiGui: String(item.nguoiGui || '').toUpperCase() === 'USER' ? 'USER' : 'AI',
          noiDung: String(item.noiDung).trim().slice(0, 500),
        }))
    : [];

  const payload = {
    tinNhan: trimmedMessage,
    ...(sanitizedHistory.length > 0 ? { lichSuGanNhat: sanitizedHistory } : {}),
  };

  const res = await api.post('/ai/chat', payload, {
    timeout: 45000,
  });
  const data = unwrap(res);

  return {
    traLoi: data?.traLoi || '',
    thoiGian: data?.thoiGian || new Date().toISOString(),
    goiYTiepTheo: Array.isArray(data?.goiYTiepTheo) ? data.goiYTiepTheo : [],
  };
};

export const sendMessage = sendAiChatMessage;
export const sendChatMessage = sendAiChatMessage;

/**
 * Gọi API AI hỗ trợ soạn thảo bài đăng gây quỹ (chỉ dành cho vai trò CANBO)
 * Endpoint: POST /api/fundraiser/ai/campaign-draft
 * @param {Object} payload - CampaignDraftRequest
 * @returns {Promise<Object>} CampaignDraftResponse
 */
export const draftCampaignContent = async (payload = {}) => {
  const cleanPayload = {
    cheDo: payload.cheDo,
    yeuCau: payload.yeuCau?.trim(),
  };

  const optionalFields = [
    'noiDungHienTai',
    'chuDe',
    'hoanCanh',
    'mucTieuDuKien',
    'thoiGianDuKien',
    'yeuCauBoSung',
  ];

  optionalFields.forEach((field) => {
    const val = typeof payload[field] === 'string' ? payload[field].trim() : payload[field];
    if (val) {
      cleanPayload[field] = val;
    }
  });

  const res = await api.post('/fundraiser/ai/campaign-draft', cleanPayload, {
    timeout: 45000,
  });
  return unwrap(res);
};
