import test from 'node:test';
import assert from 'node:assert/strict';
import { statementTotal } from './src/utils/statementTotal.js';

test('Thiếu tổng không được thay bằng 0', () => {
  for (const value of [null, undefined, '', ' ', false, [], NaN, Infinity, -1]) {
    assert.throws(() => statementTotal(value));
  }
});
test('Giữ số 0 thực và tiền thập phân', () => {
  assert.equal(statementTotal(0), 0);
  assert.equal(statementTotal('15.25'), 15.25);
});
