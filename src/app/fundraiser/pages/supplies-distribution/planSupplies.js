export function planSupplies({
  shared, soTienChung, soTienMoiEm, selectedStudentIds, students, ghiChuChung,
}) {
  const ghiChu = ghiChuChung.trim() || null;
  if (shared) {
    const amount = Number(soTienChung);
    return {
      amount,
      totalPlannedAmount: amount,
      allocation: { soTienChung: amount, ghiChuChung: ghiChu, chiTietPhanBo: [] },
    };
  }

  const amount = Number(soTienMoiEm);
  const recipients = new Map(students.map(s => [Number(s.maHocSinh || s.mahocsinh), s.tenPhuHuynh]));
  const chiTietPhanBo = selectedStudentIds.map(id => ({
    maHocSinh: Number(id),
    soTien: amount,
    nguoiNhan: recipients.get(Number(id)) || null,
    ghiChu,
  }));
  return { amount, totalPlannedAmount: chiTietPhanBo.length * amount, allocation: { chiTietPhanBo } };
}
