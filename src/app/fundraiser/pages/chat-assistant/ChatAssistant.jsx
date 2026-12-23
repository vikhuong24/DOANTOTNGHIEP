import '../../../../components/ChatBox/ChatPage.css';
// Trợ lý AI đồng hành cùng Cán bộ Quản lý Gây quỹ (CANBO)
import { useState, useRef, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { FiSend, FiCpu, FiUser, FiZap, FiCopy, FiCheck, FiArrowRight, FiTrash2, FiLock } from 'react-icons/fi';
import Card from '../../../../components/Card/Card';
import Button from '../../../../components/Button/Button';
import ChatMessageText from '../../../../components/ChatBox/ChatMessageText';
import { useNotification } from '../../../../components/Notification/Notification';
import { useChat } from '../../../../contexts/ChatContext';
import { formatRelativeTime } from '../../../../utils/formatDate';
import './ChatAssistant.css';

const QUICK_PROMPTS = [
  'Tóm tắt tình hình các chiến dịch gây quỹ hiện tại',
  'Có đề xuất tài trợ hoặc phản hồi nào đang chờ xử lý?',
  'Hướng dẫn quy trình đối soát và xác nhận đóng góp',
  'Thống kê tiến độ giải ngân các đợt phân bổ gần đây',
];

const ChatAssistant = () => {
  const navigate = useNavigate();
  const { addToast } = useNotification();
  const {
    messages,
    followUpSuggestions,
    loading,
    canUseAiChat,
    sendMessage,
    clearHistory,
  } = useChat();

  const [inputText, setInputText] = useState('');
  const [copiedId, setCopiedId] = useState(null);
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
      <div className="fundraiser-chat-assistant-page">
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
      : QUICK_PROMPTS;

  const handleSend = async (customPrompt) => {
    const text = (customPrompt !== undefined ? customPrompt : inputText).trim();
    if (!text || loading) return;
    if (customPrompt === undefined) setInputText('');
    await sendMessage(text);
  };

  const handleCopy = async (id, text) => {
    try {
      await navigator.clipboard.writeText(text);
      setCopiedId(id);
      addToast('Đã sao chép nội dung vào bộ nhớ tạm', 'info');
      setTimeout(() => setCopiedId(null), 2000);
    } catch {
      addToast('Không thể sao chép tự động', 'warning');
    }
  };

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  return (
    <div className="fundraiser-chat-assistant-page">
      <div className="page-header" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: '1rem' }}>
        <div>
          <h1 className="page-title">Trợ Lý AI Nghiệp Vụ Gây Quỹ</h1>
          <p className="page-subtitle">
            Tra cứu nhanh số liệu chiến dịch, tiến độ giải ngân, đề xuất tài trợ và hướng dẫn nghiệp vụ
          </p>
        </div>
        <div style={{ display: 'flex', gap: '0.5rem' }}>
          <Button
            variant="outline"
            size="sm"
            onClick={() => navigate('/fundraiser/campaign-create')}
          >
            <FiArrowRight /> Tạo chiến dịch mới
          </Button>
          <Button
            variant="outline"
            size="sm"
            onClick={clearHistory}
            disabled={loading || messages.length === 0}
          >
            <FiTrash2 /> Xóa lịch sử
          </Button>
        </div>
      </div>

      <div className="chat-container-layout">
        <Card className="chat-main-card" padding={false}>
          <div className="chat-messages-area">
            {messages.length === 0 ? (
              <div style={{ margin: 'auto', textAlign: 'center', color: '#666', padding: '2rem 1rem' }}>
                <FiCpu size={32} style={{ color: 'var(--primary)', marginBottom: '0.5rem' }} />
                <p style={{ margin: 0, fontWeight: 600, color: 'var(--text)' }}>
                  Xin chào Cán bộ gây quỹ! Tôi sẵn sàng hỗ trợ tra cứu và giải đáp nghiệp vụ.
                </p>
                <p style={{ margin: '0.35rem 0 0', fontSize: '0.85rem' }}>
                  Chọn gợi ý bên dưới hoặc nhập câu hỏi của bạn để bắt đầu.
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
                    <div className="chat-bubble-meta">
                      <span className="chat-bubble-time">{formatRelativeTime(msg.timestamp)}</span>
                      {msg.from === 'bot' && !msg.isError && (
                        <div className="bubble-actions">
                          <button
                            type="button"
                            className="btn-bubble-action"
                            onClick={() => handleCopy(msg.id, msg.text)}
                            title="Sao chép nội dung này"
                          >
                            {copiedId === msg.id ? <FiCheck /> : <FiCopy />}
                            {copiedId === msg.id ? 'Đã chép' : 'Sao chép'}
                          </button>
                        </div>
                      )}
                    </div>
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
              <FiZap /> Gợi ý nghiệp vụ:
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
              placeholder="Nhập câu hỏi nghiệp vụ... (Enter để gửi, Shift+Enter xuống dòng)"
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
