// Render nội dung tin nhắn AI an toàn, hỗ trợ xuống dòng và in đậm (**text**)
const renderInlineBold = (line) => {
  const parts = String(line).split(/(\*\*[^*]+\*\*)/g);
  return parts.map((part, idx) => {
    if (part.startsWith('**') && part.endsWith('**') && part.length > 4) {
      return <strong key={idx}>{part.slice(2, -2)}</strong>;
    }
    return <span key={idx}>{part}</span>;
  });
};

const ChatMessageText = ({ text }) => {
  const lines = String(text || '').split('\n');
  return (
    <>
      {lines.map((line, idx) => (
        <span key={idx}>
          {renderInlineBold(line)}
          {idx < lines.length - 1 && <br />}
        </span>
      ))}
    </>
  );
};

export default ChatMessageText;
