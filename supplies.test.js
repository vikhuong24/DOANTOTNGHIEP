import test from 'node:test';
import assert from 'node:assert/strict';
import { planSupplies } from './src/app/fundraiser/pages/supplies-distribution/planSupplies.js';

const form = {
  soTienChung: '10000000', soTienMoiEm: '150000', selectedStudentIds: [1, 2],
  students: [], ghiChuChung: ' 5 đàn organ ',
};

test('Dùng chung chỉ ghi tổng tiền, bỏ lựa chọn cá nhân trước đó', () => {
  const plan = planSupplies({ ...form, shared: true });
  assert.equal(plan.totalPlannedAmount, 10000000);
  assert.deepEqual(plan.allocation, {
    soTienChung: 10000000, ghiChuChung: '5 đàn organ', chiTietPhanBo: [],
  });
});

test('Không cần danh sách và giá trị từng em khi dùng chung', () => {
  const plan = planSupplies({ ...form, shared: true, selectedStudentIds: null, soTienMoiEm: null });
  assert.equal(plan.totalPlannedAmount, 10000000);
});

test('Cấp riêng chỉ tính theo số học sinh', () => {
  const plan = planSupplies({ ...form, shared: false });
  assert.equal(plan.totalPlannedAmount, 300000);
  assert.equal(plan.allocation.soTienChung, undefined);
  assert.deepEqual(plan.allocation.chiTietPhanBo.map(t => t.soTien), [150000, 150000]);
});
