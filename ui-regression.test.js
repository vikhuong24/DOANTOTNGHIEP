import test from 'node:test';
import assert from 'node:assert/strict';
import { classOptions, filterStudents } from './src/utils/studentFilters.js';
import { inputDate } from './src/utils/inputDate.js';
import { showUnavailableImage } from './src/utils/imageFallback.js';

const students = [{ lop: '10A', hoTen: 'Đỗ' }, { lop: '2B', moTa: 'Âm nhạc' }, { lop: '2B' }, { lop: '' }];
test('Chuyển lớp, lọc từ khóa và xóa lọc vẫn giữ đầy đủ lớp', () => {
  for (const [cls, query, count] of [['2B','',2], ['10A','do',1], ['2B','am nhac',1], ['2B','do',0], ['','',4]]) {
    assert.equal(filterStudents(students, query, cls).length, count);
    assert.deepEqual(classOptions(students), ['2B', '10A']);
  }
});
test('Ngày đầu tháng theo giờ địa phương', () => {
  const midnight = new Date(2026, 0, 1, 0, 5);
  assert.equal(inputDate(0, midnight), '2026-01-01');
  assert.equal(inputDate(30, midnight), '2026-01-31');
});
test('Ảnh dự phòng bị lỗi không làm lặp yêu cầu', () => {
  let src = 'broken', attempts = 0;
  const currentTarget = { getAttribute: () => src, setAttribute: (_, value) => { src = value; attempts++; } };
  showUnavailableImage({ currentTarget });
  showUnavailableImage({ currentTarget });
  assert.equal(attempts, 1);
});
