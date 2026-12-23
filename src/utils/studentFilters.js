function normalize(value) {
  return String(value ?? '').trim().toLowerCase().normalize('NFD')
    .replace(/\p{M}/gu, '').replaceAll('đ', 'd');
}

export function classOptions(students) {
  return [...new Set(students.map(s => s.lop?.trim()).filter(Boolean))]
    .sort((a, b) => a.localeCompare(b, 'vi', { numeric: true }));
}

export function filterStudents(students, keyword, selectedClass) {
  const query = normalize(keyword);
  return students.filter(s => (!selectedClass || s.lop?.trim() === selectedClass) &&
    (!query || [s.hoTen, s.hoten, s.lop, s.loaiHoTro, s.moTa, s.hoancanh]
      .some(value => normalize(value).includes(query))));
}
