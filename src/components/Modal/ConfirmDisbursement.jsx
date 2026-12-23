import { useState } from 'react';
import { FiCheckCircle } from 'react-icons/fi';
import Modal from './Modal';
import Button from '../Button/Button';
import { formatCurrency } from '../../utils/formatters';
import './ConfirmDisbursement.css';

export default function ConfirmDisbursement({ row, onClose, onConfirm }) {
  const [busy, setBusy] = useState(false);
  if (!row) return null;

  const submit = async () => {
    if (busy) return;
    setBusy(true);
    try {
      await onConfirm(row);
    } finally {
      setBusy(false);
      onClose();
    }
  };

  return (
    <Modal isOpen title="Xác nhận đã trao" size="sm" closable={!busy} onClose={onClose}
      footer={<>
        <Button variant="outline" disabled={busy} onClick={onClose}>Hủy</Button>
        <Button loading={busy} onClick={submit}><FiCheckCircle /> Xác nhận đã trao</Button>
      </>}>
      <div className="disburse-confirm">
        <span>Đợt #PB{row.maDotPhanBo || row.id}</span>
        <strong>{row.tenDot || row.tendot}</strong>
        {row.tongTien != null && <b>{formatCurrency(row.tongTien)}</b>}
      </div>
      <p className="disburse-confirm-note">Chỉ xác nhận khi nhà trường đã hoàn tất bàn giao. Hệ thống sẽ ghi nhận khoản chi ngay và bạn không thể hoàn tác.</p>
    </Modal>
  );
}
