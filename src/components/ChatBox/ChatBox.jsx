import { useEffect, useRef, useState } from 'react';
import { FiMessageCircle, FiX, FiSend, FiTrash2, FiCpu, FiAlertCircle } from 'react-icons/fi';
import { useChat } from '../../contexts/ChatContext';
import { formatRelativeTime } from '../../utils/formatDate';
import ChatMessageText from './ChatMessageText';
import './ChatBox.css';

const ROLE_CONFIG = {
  NHATAITRO: {
    label: 'Nhà tài trợ',
    welcome:
      'Xin chào Nhà tài trợ! Tôi là Trợ lý AI của Trường Phổ thông Chuyên biệt Nguyễn Đình Chiểu. Tôi có thể hỗ trợ bạn tra cứu tiến độ chiến dịch, lịch sử đóng góp và quy trình tài trợ.',
    prompts: [
      'Các chiến dịch nào đang cần tài trợ?',
      'Tôi đã đóng góp tổng cộng bao nhiêu tiền?',
      'Làm sao để đăng ký tài trợ?',
    ],
  },
  PHUHUYNH: {
    label: 'Phụ huynh',
    welcome:
      'Kính chào Quý phụ huynh! Tôi là Trợ lý AI của Trường Nguyễn Đình Chiểu. Bạn có thể hỏi về các khoản hỗ trợ con đã nhận, minh chứng trao tặng hoặc quy trình phản hồi.',
    prompts: [
      'Con tôi đã nhận được những hỗ trợ gì?',
      'Xem minh chứng trao tặng ở đâu?',
      'Tôi muốn gửi phản hồi sai lệch thông tin',
    ],
  },
  CANBO: {
    label: 'Cán bộ gây quỹ',
    welcome:
      'Xin chào Cán bộ quản lý gây quỹ! Tôi là Trợ lý AI hỗ trợ tra cứu số liệu chiến dịch, tiến độ giải ngân và quy trình nghiệp vụ trên hệ thống.',
    prompts: [
      'Tóm tắt tình hình các chiến dịch hiện tại',
      'Có đề xuất tài trợ nào đang chờ xử lý?',
      'Hướng dẫn quy trình đối soát đóng góp',
    ],
  },
};

const ChatBox = () => {
  const {
    messages,
    followUpSuggestions,
    loading,
    isOpen,
    role,
    canUseAiChat,
    sendMessage,
    clearHistory,
    toggleChat,
  } = useChat();

  const [input, setInput] = useState('');
  const messagesEndRef = useRef(null);
  const inputRef = useRef(null);

  // Tự động cuộn xuống tin nhắn mới nhất
  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, loading, isOpen]);

  // Tự động điều chỉnh chiều cao textarea theo nội dung
  useEffect(() => {
    const el = inputRef.current;
    if (!el) return;
    el.style.height = 'auto';
    el.style.height = `${Math.min(el.scrollHeight, 120)}px`;
  }, [input, isOpen]);

  // Focus vào ô nhập khi mở hộp thoại
  useEffect(() => {
    if (isOpen && canUseAiChat) {
      setTimeout(() => inputRef.current?.focus(), 180);
    }
  }, [isOpen, canUseAiChat]);

  // Chỉ hiển thị cho NHATAITRO, PHUHUYNH, CANBO
  if (!canUseAiChat) return null;

  const roleConfig = ROLE_CONFIG[role] || ROLE_CONFIG.NHATAITRO;
  const activePrompts =
    followUpSuggestions && followUpSuggestions.length > 0
      ? followUpSuggestions.slice(0, 2)
      : roleConfig.prompts;

  const handleSend = async (customText) => {
    const text = (customText !== undefined ? customText : input).trim();
    if (!text || loading) return;
    if (customText === undefined) setInput('');
    await sendMessage(text);
  };

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  return (
    <div className="chatbox-bubble">
      {isOpen && (
        <div className="chatbox-window" role="dialog" aria-label="Trợ lý AI Trường Nguyễn Đình Chiểu">
          {/* Header */}
          <div className="chatbox-header">
            <div className="chatbox-header-avatar">
              <FiCpu />
            </div>
            <div className="chatbox-header-info">
              <div className="chatbox-header-name">Trợ lý AI NĐC</div>
              <div className="chatbox-header-status">
                <span className="chatbox-status-dot" /> Trực tuyến • {roleConfig.label}
              </div>
            </div>
            <div className="chatbox-header-actions">
              <button
                type="button"
                className="chatbox-header-btn"
                onClick={clearHistory}
                disabled={loading || messages.length === 0}
                title="Xóa lịch sử hội thoại"
                aria-label="Xóa lịch sử chat"
              >
                <FiTrash2 size={15} />
              </button>
              <button
                type="button"
                className="chatbox-header-btn"
                onClick={toggleChat}
                title="Đóng"
                aria-label="Đóng chat"
              >
                <FiX size={17} />
              </button>
            </div>
          </div>

          {/* Gợi ý nhanh / Câu hỏi tiếp theo */}
          <div className="chatbox-prompts">
            {activePrompts.map((p, idx) => (
              <button
                key={idx}
                type="button"
                className="chatbox-prompt-btn"
                onClick={() => handleSend(p)}
                disabled={loading}
              >
                {p}
              </button>
            ))}
          </div>

          {/* Vùng tin nhắn */}
          <div className="chatbox-messages">
            {messages.length === 0 ? (
              <div className="chatbox-empty-state">
                <div className="chatbox-empty-icon">
                  <FiCpu size={24} />
                </div>
                <p className="chatbox-empty-text">{roleConfig.welcome}</p>
                <span className="chatbox-empty-hint">
                  Chọn gợi ý phía trên hoặc nhập câu hỏi bên dưới để bắt đầu.
                </span>
              </div>
            ) : (
              messages.map((msg) => (
                <div
                  key={msg.id}
                  className={`chatbox-msg chatbox-msg--${msg.from} ${msg.isError ? 'chatbox-msg--error' : ''}`}
                >
                  <div className="chatbox-msg-avatar">
                    {msg.isError ? <FiAlertCircle /> : msg.from === 'bot' ? <FiCpu /> : 'Tôi'}
                  </div>
                  <div className="chatbox-msg-body">
                    <div className="chatbox-msg-bubble">
                      <ChatMessageText text={msg.text} />
                    </div>
                    <div className="chatbox-msg-time">{formatRelativeTime(msg.timestamp)}</div>
                  </div>
                </div>
              ))
            )}

            {loading && (
              <div className="chatbox-msg chatbox-msg--bot">
                <div className="chatbox-msg-avatar">
                  <FiCpu />
                </div>
                <div className="chatbox-typing" aria-label="AI đang trả lời">
                  <span />
                  <span />
                  <span />
                </div>
              </div>
            )}

            <div ref={messagesEndRef} />
          </div>

          {/* Ô nhập tin nhắn */}
          <div className="chatbox-input-area">
            <textarea
              ref={inputRef}
              className="chatbox-input"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              onKeyDown={handleKeyDown}
              placeholder="Nhập câu hỏi... (Enter gửi, Shift+Enter xuống dòng)"
              rows={1}
              maxLength={1000}
              disabled={loading}
              aria-label="Nhập tin nhắn"
            />
            <button
              type="button"
              className="chatbox-send"
              onClick={() => handleSend()}
              disabled={!input.trim() || loading}
              aria-label="Gửi tin nhắn"
            >
              <FiSend size={16} />
            </button>
          </div>
        </div>
      )}

      {/* Nút mở/đóng bong bóng chat */}
      <button
        type="button"
        className="chatbox-trigger"
        onClick={toggleChat}
        aria-label={isOpen ? 'Đóng trợ lý AI' : 'Mở trợ lý AI NĐC'}
        title="Trợ lý AI NĐC"
      >
        {isOpen ? <FiX size={22} /> : <FiMessageCircle size={22} />}
      </button>
    </div>
  );
};

export default ChatBox;
