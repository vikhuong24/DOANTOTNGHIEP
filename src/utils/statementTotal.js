export function statementTotal(value) {
  if (!['number', 'string'].includes(typeof value) || !String(value).trim() ||
      !Number.isFinite(Number(value)) || Number(value) < 0) {
    throw new Error('Chưa có tổng tiền đầy đủ cho bộ lọc này');
  }
  return Number(value);
}
