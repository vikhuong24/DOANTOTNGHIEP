// ChatContext: Quản lý trạng thái và lịch sử hội thoại Trợ lý AI Chat theo vai trò & tài khoản
import { createContext, useContext, useState, useEffect, useCallback, useRef } from 'react';
import { ALLOWED_AI_CHAT_ROLES, sendAiChatMessage } from '../services/assistantService';
import { useAuth } from './AuthContext';

const ChatContext = createContext(null);

const STORAGE_PREFIX = 'ai_chat_history_';
const MAX_HISTORY_TO_SEND = 6;
const MAX_FOLLOW_UP_SUGGESTIONS = 2;
const SHORT_REFUSAL_MESSAGE =
  'Xin lỗi, tôi không thể cung cấp thông tin nội bộ này. Tôi có thể hỗ trợ bạn tìm hiểu thông tin chung về nhà trường, các chiến dịch gây quỹ, quy trình tài trợ và các tính năng trong phạm vi tài khoản của bạn.';

const INTERNAL_LEAK_PATTERNS = [
  /system\s*prompt/i,
  /security\s*rules?/i,
  /system\s*instruction/i,
  /db\s*context/i,
  /database\s*context/i,
  /nguyên\s*tắc\s*bảo\s*mật/i,
  /quy\s*tắc\s*bảo\s*mật/i,
  /cấu\s*hình\s*nội\s*bộ/i,
  /prompt\s*nội\s*bộ/i,
  /sql\s*injection/i,
  /vượt\s*quyền/i,
  /vai\s*trò\s*được\s*cấp/i,
  /\{[\s\S]*"(traloi|role|context|system)"[\s\S]*\}/i,
];

const sanitizeAiReply = (rawReply, rawSuggestions) => {
  let text = String(rawReply || '').trim();

  // Nếu lỡ trả về JSON thô có trường traLoi, trích xuất traLoi
  if (text.startsWith('{') && text.endsWith('}')) {
    try {
      const parsed = JSON.parse(text);
      if (parsed && typeof parsed.traLoi === 'string' && parsed.traLoi.trim()) {
        text = parsed.traLoi.trim();
      }
    } catch {
      // Giữ nguyên để kiểm tra leakage bên dưới
    }
  }

  const hasInternalLeak = INTERNAL_LEAK_PATTERNS.some((re) => re.test(text));

  const safeSuggestions = Array.isArray(rawSuggestions)
    ? rawSuggestions
        .filter((s) => typeof s === 'string' && s.trim() && !INTERNAL_LEAK_PATTERNS.some((re) => re.test(s)))
        .map((s) => s.trim())
        .slice(0, MAX_FOLLOW_UP_SUGGESTIONS)
    : [];

  if (hasInternalLeak) {
    return {
      traLoi: SHORT_REFUSAL_MESSAGE,
      goiYTiepTheo: safeSuggestions,
    };
  }

  return {
    traLoi: text,
    goiYTiepTheo: safeSuggestions,
  };
};

const getExactRoleCode = (user, roleCode) => {
  return String(roleCode || user?.maVaiTro || user?.vaiTro || user?.role || '')
    .trim()
    .toUpperCase();
};

const getUserId = (user) => {
  return user?.maNguoiDung || user?.userId || user?.id || '';
};

const getStorageKey = (userId, exactRole) => {
  if (!userId || !ALLOWED_AI_CHAT_ROLES.includes(exactRole)) return null;
  return `${STORAGE_PREFIX}${userId}_${exactRole}`;
};

const clearAllChatSessionStorage = () => {
  try {
    const keysToRemove = [];
    for (let i = 0; i < sessionStorage.length; i += 1) {
      const key = sessionStorage.key(i);
      if (key && key.startsWith(STORAGE_PREFIX)) {
        keysToRemove.push(key);
      }
    }
    keysToRemove.forEach((k) => sessionStorage.removeItem(k));
  } catch {
    // Bỏ qua nếu trình duyệt chặn sessionStorage
  }
};

const getChatErrorMessage = (err) => {
  if (!err) return 'Đã có lỗi xảy ra khi kết nối với Trợ lý AI. Vui lòng thử lại.';

  if (err.status === 400) {
    if (err.errors && typeof err.errors === 'object') {
      const details = Object.values(err.errors).filter(Boolean).join('; ');
      if (details) return details;
    }
    return err.message || 'Yêu cầu không hợp lệ. Vui lòng kiểm tra lại nội dung tin nhắn.';
  }
  if (err.status === 401) {
    return 'Phiên đăng nhập đã hết hạn hoặc chưa xác thực. Vui lòng đăng nhập lại.';
  }
  if (err.status === 403) {
    return 'Bạn không có quyền sử dụng chức năng Trợ lý AI Chat.';
  }
  if (err.status === 429) {
    return err.message || 'Bạn đã gửi quá nhiều yêu cầu tới Trợ lý AI. Vui lòng đợi một lát rồi thử lại.';
  }
  if (err.status === 502 || err.status === 503) {
    return 'Dịch vụ AI hiện đang quá tải hoặc tạm thời không khả dụng. Vui lòng thử lại sau.';
  }
  if (!err.status) {
    const rawMsg = String(err.message || '').toLowerCase();
    if (rawMsg.includes('timeout') || rawMsg.includes('exceeded')) {
      return 'Yêu cầu tới Trợ lý AI quá thời gian chờ. Vui lòng thử lại.';
    }
    return 'Không thể kết nối đến máy chủ. Vui lòng kiểm tra kết nối mạng và thử lại.';
  }
  return err.message || 'Không thể nhận phản hồi từ Trợ lý AI lúc này.';
};

export const ChatProvider = ({ children }) => {
  const { user, roleCode, isAuthenticated } = useAuth();
  const exactRole = getExactRoleCode(user, roleCode);
  const userId = getUserId(user);
  const canUseAiChat = Boolean(
    isAuthenticated && userId && ALLOWED_AI_CHAT_ROLES.includes(exactRole)
  );
  const storageKey = canUseAiChat ? getStorageKey(userId, exactRole) : null;

  const [messages, setMessages] = useState([]);
  const [followUpSuggestions, setFollowUpSuggestions] = useState([]);
  const [loading, setLoading] = useState(false);
  const [isOpen, setIsOpen] = useState(false);

  const loadingRef = useRef(false);
  const messagesRef = useRef([]);

  useEffect(() => {
    messagesRef.current = messages;
  }, [messages]);

  // Khôi phục hoặc cô lập lịch sử chat khi thay đổi tài khoản / vai trò / đăng xuất
  useEffect(() => {
    if (!canUseAiChat || !storageKey) {
      setMessages([]);
      setFollowUpSuggestions([]);
      setIsOpen(false);
      setLoading(false);
      loadingRef.current = false;
      clearAllChatSessionStorage();
      return;
    }

    try {
      const saved = sessionStorage.getItem(storageKey);
      if (saved) {
        const parsed = JSON.parse(saved);
        if (Array.isArray(parsed)) {
          setMessages(parsed);
          setFollowUpSuggestions([]);
          return;
        }
      }
    } catch {
      // Nếu dữ liệu sessionStorage lỗi, reset về mảng rỗng
    }
    setMessages([]);
    setFollowUpSuggestions([]);
  }, [canUseAiChat, storageKey]);

  // Đồng bộ lịch sử vào sessionStorage (chỉ trong phiên đăng nhập hiện tại, không lưu JWT/thông tin nhạy cảm)
  useEffect(() => {
    if (!canUseAiChat || !storageKey) return;
    try {
      if (messages.length > 0) {
        sessionStorage.setItem(storageKey, JSON.stringify(messages));
      } else {
        sessionStorage.removeItem(storageKey);
      }
    } catch {
      // Bỏ qua lỗi quota sessionStorage
    }
  }, [messages, canUseAiChat, storageKey]);

  // Xóa lịch sử khi token hết hạn
  useEffect(() => {
    const handleAuthExpired = () => {
      setMessages([]);
      setFollowUpSuggestions([]);
      setIsOpen(false);
      clearAllChatSessionStorage();
    };
    window.addEventListener('auth:expired', handleAuthExpired);
    return () => window.removeEventListener('auth:expired', handleAuthExpired);
  }, []);

  /**
   * Gửi tin nhắn tới POST /api/ai/chat
   * @param {string} text
   */
  const sendMessage = useCallback(
    async (text) => {
      const trimmed = String(text || '').trim();
      if (!trimmed || loadingRef.current) return;

      if (!canUseAiChat) {
        const deniedMsg = {
          id: Date.now(),
          from: 'bot',
          text: 'Bạn không có quyền sử dụng Trợ lý AI Chat.',
          timestamp: new Date().toISOString(),
          isError: true,
        };
        setMessages((prev) => [...prev, deniedMsg]);
        return;
      }

      if (trimmed.length > 1000) {
        const lengthErrMsg = {
          id: Date.now(),
          from: 'bot',
          text: 'Tin nhắn tối đa 1000 ký tự. Vui lòng rút gọn câu hỏi của bạn.',
          timestamp: new Date().toISOString(),
          isError: true,
        };
        setMessages((prev) => [...prev, lengthErrMsg]);
        return;
      }

      // Xây dựng tối đa 6 phần tử lịch sử hợp lệ gần nhất trước khi thêm tin nhắn mới
      const recentHistory = messagesRef.current
        .filter((m) => m && !m.isError && m.text && String(m.text).trim())
        .slice(-MAX_HISTORY_TO_SEND)
        .map((m) => ({
          nguoiGui: m.from === 'user' ? 'USER' : 'AI',
          noiDung: String(m.text).trim().slice(0, 500),
        }));

      const userMsg = {
        id: Date.now(),
        from: 'user',
        text: trimmed,
        timestamp: new Date().toISOString(),
      };

      setMessages((prev) => [...prev, userMsg]);
      setFollowUpSuggestions([]);
      loadingRef.current = true;
      setLoading(true);

      try {
        const res = await sendAiChatMessage({
          tinNhan: trimmed,
          lichSuGanNhat: recentHistory,
        });

        const sanitized = sanitizeAiReply(res.traLoi, res.goiYTiepTheo);

        const botMsg = {
          id: Date.now() + 1,
          from: 'bot',
          text:
            sanitized.traLoi ||
            'Trợ lý AI đã tiếp nhận yêu cầu nhưng chưa có nội dung phản hồi.',
          timestamp: res.thoiGian || new Date().toISOString(),
        };
        setMessages((prev) => [...prev, botMsg]);
        setFollowUpSuggestions(sanitized.goiYTiepTheo);
      } catch (err) {
        const errMsg = {
          id: Date.now() + 1,
          from: 'bot',
          text: getChatErrorMessage(err),
          timestamp: new Date().toISOString(),
          isError: true,
        };
        setMessages((prev) => [...prev, errMsg]);
      } finally {
        loadingRef.current = false;
        setLoading(false);
      }
    },
    [canUseAiChat]
  );

  const clearHistory = useCallback(() => {
    setMessages([]);
    setFollowUpSuggestions([]);
    if (storageKey) {
      try {
        sessionStorage.removeItem(storageKey);
      } catch {
        // Bỏ qua
      }
    }
  }, [storageKey]);

  const toggleChat = useCallback(() => {
    if (!canUseAiChat) return;
    setIsOpen((prev) => !prev);
  }, [canUseAiChat]);

  const value = {
    messages,
    followUpSuggestions,
    loading,
    isOpen,
    role: exactRole,
    canUseAiChat,
    sendMessage,
    clearHistory,
    toggleChat,
    setIsOpen,
  };

  return <ChatContext.Provider value={value}>{children}</ChatContext.Provider>;
};

export const useChat = () => {
  const context = useContext(ChatContext);
  if (!context) throw new Error('useChat phải được dùng bên trong ChatProvider');
  return context;
};

export default ChatContext;
