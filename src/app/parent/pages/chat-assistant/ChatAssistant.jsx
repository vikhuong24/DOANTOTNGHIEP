import '../../../../components/ChatBox/ChatPage.css';
// Trang Trợ lý AI giải đáp chính sách cho Phụ huynh (PHUHUYNH)
import { useState, useRef, useEffect } from 'react';
import { FiSend, FiCpu, FiUser, FiHelpCircle, FiTrash2, FiLock } from 'react-icons/fi';
import Card from '../../../../components/Card/Card';
import Button from '../../../../components/Button/Button';
import ChatMessageText from '../../../../components/ChatBox/ChatMessageText';
import { useChat } from '../../../../contexts/ChatContext';
import { formatRelativeTime } from '../../../../utils/formatDate';
import './ChatAssistant.css';

const QUICK_QUESTIONS = [
  'Con tôi đã nhận được những khoản hỗ trợ gì?',
  'Xem minh chứng trao tặng và hình ảnh ở đâu?',
  'Làm sao để biết tiền tài trợ đã được giải ngân?',
  'Tôi phát hiện sai lệch thông tin thì phản hồi thế nào?',
];

const ChatAssistant = () => {
  const {
    messages,
    followUpSuggestions,
    loading,
    canUseAiChat,
    sendMessage,
    clearHistory,
  } = useChat();
  const [inputText, setInputText] = useState('');
  const messagesEndRef = useRef(null);
  const textareaRef = useRef(null);

  useEffect(() => {
    const area = messagesEndRef.current?.parentElement;
    if (area) area.scrollTop = area.scrollHeight;
  }, [messages, loading]);

  useEffect(() => {
    const el = textareaRef.current;
    if (!el) return;
    el.style.height = 'auto';
    el.style.height = `${Math.min(el.scrollHeight, 150)}px`;
  }, [inputText]);

  if (!canUseAiChat) {
    return (
      <div className="parent-chat-assistant-page">
        <Card>
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', color: '#991b1b' }}>
            <FiLock size={20} />
            <span>
              Chức năng Trợ lý AI Chat chỉ dành cho Nhà tài trợ (NHATAITRO), Phụ huynh (PHUHUYNH) và Cán bộ gây quỹ (CANBO).
            </span>
          </div>
        </Card>
      </div>
    );
  }

  const activePrompts =
    followUpSuggestions && followUpSuggestions.length > 0
      ? followUpSuggestions
      : QUICK_QUESTIONS;

  const handleSend = async (customText) => {
    const text = (customText !== undefined ? customText : inputText).trim();
    if (!text || loading) return;
    if (customText === undefined) setInputText('');
    await sendMessage(text);
  };

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  return (
    <div className="parent-chat-assistant-page">
      <div className="page-header" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: '1rem' }}>
        <div>
          <h1 className="page-title">Trợ Lý AI Đồng Hành Cùng Phụ Huynh</h1>
          <p className="page-subtitle">
            Giải đáp tức thời về lịch sử hỗ trợ của học sinh, minh chứng trao tặng và quy trình phản hồi
          </p>
        </div>
        <Button
          variant="outline"
          size="sm"
          onClick={clearHistory}
          disabled={loading || messages.length === 0}
        >
          <FiTrash2 /> Xóa lịch sử
        </Button>
      </div>

      <div className="chat-container-layout">
        <Card className="chat-main-card" padding={false}>
          <div className="chat-messages-area">
            {messages.length === 0 ? (
              <div style={{ margin: 'auto', textAlign: 'center', color: '#666', padding: '2rem 1rem' }}>
                <FiCpu size={32} style={{ color: 'var(--primary)', marginBottom: '0.5rem' }} />
                <p style={{ margin: 0, fontWeight: 600, color: 'var(--text)' }}>
                  Kính chào Quý phụ huynh! Tôi có thể hỗ trợ thông tin gì cho gia đình hôm nay?
                </p>
                <p style={{ margin: '0.35rem 0 0', fontSize: '0.85rem' }}>
                  Chọn câu hỏi gợi ý hoặc nhập nội dung bên dưới để bắt đầu.
                </p>
              </div>
            ) : (
              messages.map((msg) => (
                <div
                  key={msg.id}
                  className={`chat-bubble-row ${msg.from === 'user' ? 'row-user' : 'row-assistant'}`}
                >
                  <div className="chat-avatar">
                    {msg.from === 'user' ? <FiUser /> : <FiCpu />}
                  </div>
                  <div className="chat-bubble-content">
                    <div
                      className="chat-bubble-text"
                      style={
                        msg.isError
                          ? { background: '#fde8e8', color: '#991b1b', borderColor: '#f5c6c6' }
                          : undefined
                      }
                    >
                      <ChatMessageText text={msg.text} />
                    </div>
                    <span className="chat-bubble-time">{formatRelativeTime(msg.timestamp)}</span>
                  </div>
                </div>
              ))
            )}

            {loading && (
              <div className="chat-bubble-row row-assistant">
                <div className="chat-avatar">
                  <FiCpu />
                </div>
                <div className="chat-bubble-content">
                  <div className="chat-typing-dots">
                    <span />
                    <span />
                    <span />
                  </div>
                </div>
              </div>
            )}
            <div ref={messagesEndRef} />
          </div>

          <div className="chat-quick-questions">
            <span className="quick-label">
              <FiHelpCircle /> Gợi ý câu hỏi:
            </span>
            <div className="quick-chips">
              {activePrompts.map((q, idx) => (
                <button
                  key={idx}
                  type="button"
                  className="quick-chip-btn"
                  onClick={() => handleSend(q)}
                  disabled={loading}
                >
                  {q}
                </button>
              ))}
            </div>
          </div>

          <div className="chat-input-bar">
            <textarea
              ref={textareaRef}
              className="chat-textarea"
              placeholder="Nhập câu hỏi của phụ huynh tại đây... (Enter để gửi, Shift+Enter xuống dòng)"
              rows={1}
              maxLength={1000}
              disabled={loading}
              value={inputText}
              onChange={(e) => setInputText(e.target.value)}
              onKeyDown={handleKeyDown}
            />
            <Button
              variant="primary"
              onClick={() => handleSend()}
              disabled={loading || !inputText.trim()}
              size="md"
            >
              <FiSend /> Gửi
            </Button>
          </div>
        </Card>
      </div>
    </div>
  );
};

export default ChatAssistant;
