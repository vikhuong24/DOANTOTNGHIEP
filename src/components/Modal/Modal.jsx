// Modal component - title, children, footer, onClose, overlay
import { useLayoutEffect, useRef, useId } from 'react';
import { FiX } from 'react-icons/fi';
import './Modal.css';

const Modal = ({
  isOpen,
  onClose,
  title,
  children,
  footer,
  size = 'md',
  closable = true,
}) => {
  const dialog = useRef(null);
  const titleId = useId();
  useLayoutEffect(() => {
    if (!isOpen) return;
    const opener = document.activeElement;
    const overflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    dialog.current.focus();
    return () => {
      document.body.style.overflow = overflow;
      opener?.focus();
    };
  }, [isOpen]);

  const handleKeys = (event) => {
    if (event.defaultPrevented) return;
    if (event.key === 'Escape' && closable) {
      event.stopPropagation();
      onClose?.();
    }
    if (event.key !== 'Tab') return;
    const controls = Array.from(dialog.current.querySelectorAll(
      'button, a[href], input, select, textarea, [tabindex]'
    )).filter(el => el.tabIndex >= 0 && !el.matches(':disabled') && el.getClientRects().length);
    const first = controls[0];
    const last = controls.at(-1);
    if (!first || document.activeElement === dialog.current ||
        document.activeElement === (event.shiftKey ? first : last)) {
      event.preventDefault();
      (event.shiftKey ? last : first)?.focus();
    }
  };

  if (!isOpen) return null;

  return (
    <div className="modal-overlay" onClick={closable ? onClose : undefined}>
      <div
        className={`modal modal--${size}`}
        onClick={(e) => e.stopPropagation()}
        role="dialog"
        ref={dialog}
        tabIndex={-1}
        onKeyDown={handleKeys}
        aria-labelledby={title ? titleId : undefined}
        aria-label={title ? undefined : 'Hộp thoại'}
        aria-modal="true"
      >
        {(title || closable) && (
          <div className="modal-header">
            {title && <h2 id={titleId} className="modal-title">{title}</h2>}
            {closable && (
              <button className="modal-close" onClick={onClose} aria-label="Đóng">
                <FiX size={20} />
              </button>
            )}
          </div>
        )}
        <div className="modal-body">{children}</div>
        {footer && <div className="modal-footer">{footer}</div>}
      </div>
    </div>
  );
};

export default Modal;
