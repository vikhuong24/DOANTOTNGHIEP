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
 * AI hỗ trợ cán bộ tạo nội dung bài đăng gây quỹ (legacy - dùng cho ChatAssistant hiện tại)
 */
export const generateCampaignContent = async (params = {}) => {
  const topic = params.topic || params.tieude || 'Hỗ trợ học sinh khiếm thị trường Nguyễn Đình Chiểu';
  return (
    `🌟 CHƯƠNG TRÌNH GÂY QUỸ: ${topic.toUpperCase()} 🌟\n\n` +
    `Kính gửi quý Nhà hảo tâm, các tổ chức thiện nguyện và các bậc phụ huynh,\n\n` +
    `Trường Phổ Thông Chuyên Biệt Nguyễn Đình Chiểu Đà Nẵng hiện đang nuôi dạy và đào tạo hơn 200 em học sinh khiếm thị, đa tật. Hoàn cảnh gia đình của nhiều em thuộc diện hộ nghèo, khó khăn tại các vùng sâu vùng xa miền Trung.\n\n` +
    `Nhằm tạo điều kiện tốt nhất cho các em tiếp cận tri thức và hòa nhập xã hội, nhà trường kêu gọi sự chung tay đóng góp của cộng đồng cho chương trình "${topic}".\n\n` +
    `🎯 Mục tiêu: Trang bị trang thiết bị chuyên dụng và trao học bổng tiếp sức đến trường.\n` +
    `🤝 Cam kết minh bạch: Toàn bộ dòng tiền ủng hộ được cập nhật sao kê công khai 100% và bàn giao tận tay các em với biên bản, hình ảnh minh chứng rõ ràng.\n\n` +
    `Trân trọng cảm ơn tấm lòng vàng của quý vị!`
  );
};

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
