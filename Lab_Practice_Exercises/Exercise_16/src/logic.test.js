import test from 'node:test';
import assert from 'node:assert/strict';
import { calculateMarksSummary, filterStudents } from './logic.js';

test('calculateMarksSummary computes total, average, and PASS/FAIL', () => {
  const pass = calculateMarksSummary([80, 90, 85]);
  assert.equal(pass.total, 255);
  assert.equal(pass.average, 85);
  assert.equal(pass.status, 'PASS');

  const fail = calculateMarksSummary([90, 20, 80]);
  assert.equal(fail.status, 'FAIL');
});

test('filterStudents searches by name, department, or ID', () => {
  const list = [
    { studentId: 101, studentName: 'Ananya', department: 'CSE', marks: 91 },
    { studentId: 102, studentName: 'Ravi', department: 'ECE', marks: 84 }
  ];
  assert.equal(filterStudents(list, 'cse').length, 1);
  assert.equal(filterStudents(list, 'Ravi')[0].studentId, 102);
  assert.equal(filterStudents(list, '').length, 2);
});
