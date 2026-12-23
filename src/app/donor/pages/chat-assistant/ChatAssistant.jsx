// ChatAssistant: Trợ lý ảo AI hỗ trợ giải đáp quy trình tài trợ cho Nhà tài trợ (NHATAITRO)
import { useState, useRef, useEffect } from 'react';
import { FiSend, FiTrash2, FiCpu, FiLock } from 'react-icons/fi';
import Button from '../../../../components/Button/Button';
import Card from '../../../../components/Card/Card';
import ChatMessageText from '../../../../components/ChatBox/ChatMessageText';
import { useChat } from '../../../../contexts/ChatContext';
import { formatRelativeTime } from '../../../../utils/formatDate';
import './ChatAssistant.css';

const QUICK_QUESTIONS = [
  'Các chiến dịch nào đang cần tài trợ?',
  'Tôi đã đóng góp tổng cộng bao nhiêu tiền?',
  'Làm sao để đăng ký tài trợ cho học sinh?',
  'Quy trình giải ngân và sao kê diễn ra như thế nào?',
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
  const endRef = useRef(null);
  const textareaRef = useRef(null);

  useEffect(() => {
    const area = endRef.current?.parentElement;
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
      <div className="chat-assistant-page">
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

  const handleSend = async (textToSend) => {
    const text = (textToSend !== undefined ? textToSend : inputText).trim();
    if (!text || loading) return;
    if (textToSend === undefined) setInputText('');
    await sendMessage(text);
  };

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  return (
    <div className="chat-assistant-page">
      <div className="assistant-header">
        <h1>Trợ lý AI Nhà Tài Trợ</h1>
        <p>
          Hỗ trợ tra cứu thông tin chiến dịch gây quỹ, lịch sử đóng góp và quy trình tài trợ minh bạch.
        </p>
      </div>

      <div className="assistant-chat-container">
        <div className="assistant-chat-head">
          <div className="assistant-bot-profile">
            <div className="assistant-bot-avatar">
              <FiCpu />
            </div>
            <div>
              <div style={{ fontWeight: 700, color: 'var(--text)' }}>
                Trợ lý AI - Quỹ Trường Nguyễn Đình Chiểu
              </div>
              <div
                style={{
                  fontSize: '0.8rem',
                  color: 'var(--primary)',
                  display: 'flex',
                  alignItems: 'center',
                  gap: '4px',
                }}
              >
                <span
                  style={{
                    width: '6px',
                    height: '6px',
                    background: 'var(--success)',
                    borderRadius: '50%',
                    display: 'inline-block',
                  }}
                />
                Sẵn sàng giải đáp
              </div>
            </div>
          </div>

          <button
            type="button"
            className="btn btn--outline btn--sm"
            onClick={clearHistory}
            disabled={loading || messages.length === 0}
            title="Làm mới cuộc trò chuyện"
          >
            <FiTrash2 /> Xóa lịch sử
          </button>
        </div>

        <div className="assistant-quick-prompts">
          {activePrompts.map((q, idx) => (
            <button
              key={idx}
              type="button"
              className="prompt-chip"
              onClick={() => handleSend(q)}
              disabled={loading}
            >
              {q}
            </button>
          ))}
        </div>

        <div className="assistant-messages-body">
          {messages.length === 0 ? (
            <div style={{ margin: 'auto', textAlign: 'center', color: '#666', padding: '2rem 1rem' }}>
              <FiCpu size={32} style={{ color: 'var(--primary)', marginBottom: '0.5rem' }} />
              <p style={{ margin: 0, fontWeight: 600, color: 'var(--text)' }}>
                Xin chào Nhà tài trợ! Bạn cần hỗ trợ thông tin gì hôm nay?
              </p>
              <p style={{ margin: '0.35rem 0 0', fontSize: '0.85rem' }}>
                Chọn gợi ý phía trên hoặc nhập câu hỏi bên dưới để bắt đầu hội thoại.
              </p>
            </div>
          ) : (
            messages.map((msg) => (
              <div
                key={msg.id}
                className={`assistant-bubble-row assistant-bubble-row--${msg.from}`}
              >
                <div>
                  <div
                    className="assistant-bubble"
                    style={
                      msg.isError
                        ? { background: '#fde8e8', color: '#991b1b', borderColor: '#f5c6c6' }
                        : undefined
                    }
                  >
                    <ChatMessageText text={msg.text} />
                  </div>
                  <div
                    style={{
                      fontSize: '0.7rem',
                      color: '#aaa',
                      marginTop: '3px',
                      textAlign: msg.from === 'user' ? 'right' : 'left',
                    }}
                  >
                    {formatRelativeTime(msg.timestamp)}
                  </div>
                </div>
              </div>
            ))
          )}

          {loading && (
            <div className="assistant-bubble-row assistant-bubble-row--bot">
              <div className="assistant-bubble" style={{ color: '#888', fontStyle: 'italic' }}>
                Trợ lý AI đang xử lý câu trả lời...
              </div>
            </div>
          )}

          <div ref={endRef} />
        </div>

        <div className="assistant-input-bar">
          <textarea
            ref={textareaRef}
            className="assistant-textarea"
            rows={1}
            placeholder="Nhập câu hỏi của bạn... (Enter để gửi, Shift+Enter xuống dòng)"
            value={inputText}
            maxLength={1000}
            disabled={loading}
            onChange={(e) => setInputText(e.target.value)}
            onKeyDown={handleKeyDown}
          />
          <Button
            variant="primary"
            onClick={() => handleSend()}
            disabled={!inputText.trim() || loading}
          >
            <FiSend /> Gửi
          </Button>
        </div>
      </div>
    </div>
  );
};

export default ChatAssistant;
