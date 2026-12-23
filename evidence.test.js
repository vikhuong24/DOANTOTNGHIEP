import test from 'node:test';
import assert from 'node:assert/strict';
import { queueFiles, uploadBatch } from './src/app/fundraiser/pages/disbursement-progress/evidenceBatch.js';

const photo = new File(['image'], 'anh.jpg');
const invoice = new File(['invoice'], 'bill.PDF');
const fields = { madotphanbo: 9, mabaitaitro: 4, mota: '' };

test('Chọn cùng lúc hoặc thêm lần lượt, không trùng tệp', () => {
  const { entries } = queueFiles([], [photo, invoice]);
  assert.deepEqual(entries.map(item => item.type), ['HINHANH', 'HOADON']);
  assert.deepEqual(queueFiles(queueFiles([], [photo]).entries, [photo, invoice]).entries, entries);
  assert.equal(queueFiles([], [new File([], 'empty.pdf'), new File(['x'], 'x.txt'),
    { name: 'large.jpg', size: 20 * 1024 * 1024 + 1 }]).errors.length, 3);
});

test('Một multipart chứa ảnh và hóa đơn, chỉ gửi lại hóa đơn lỗi', async () => {
  const { entries } = queueFiles([], [photo, invoice]);
  const sent = [];
  const failed = await uploadBatch(entries, fields, async form => {
    sent.push(form);
    return [{ index: 0, saved: true }, { index: 1, saved: false, error: 'Tệp lỗi' }];
  });
  assert.equal(sent.length, 1);
  assert.equal(sent[0].get('madotphanbo'), '9');
  assert.equal(sent[0].get('mabaitaitro'), '4');
  assert.equal(sent[0].get('loaitailieu'), 'HINHANH,HOADON');
  assert.deepEqual(sent[0].getAll('files'), [photo, invoice]);
  assert.equal(failed.length, 1);
  assert.deepEqual(await uploadBatch(failed, fields, async form => {
    sent.push(form);
    return [{ index: 0, saved: true }];
  }), []);
  assert.deepEqual(sent[1].getAll('files'), [invoice]);
});

test('Ảnh chụp hóa đơn được phân loại riêng', async () => {
  const { entries } = queueFiles([], [photo]);
  entries[0].type = 'HOADON';
  const sent = [];
  await uploadBatch(entries, fields, async form => sent.push(form));
  assert.equal(sent[0].get('loaitailieu'), 'HOADON');
});

test('Mất kết nối không được báo thành công', async () => {
  const { entries } = queueFiles([], [photo, invoice]);
  const failed = await uploadBatch(entries, fields, async () => { throw new Error('offline'); });
  assert.equal(failed.length, 2);
});
