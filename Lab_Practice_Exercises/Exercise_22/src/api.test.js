import test from 'node:test';
import assert from 'node:assert/strict';
import { searchStudents } from './api.js';

test('searchStudents filters by name or department', () => {
  const list = [
    { studentId: 1, studentName: 'Ananya', department: 'CSE', email: 'a@example.com', marks: 91 },
    { studentId: 2, studentName: 'Ravi', department: 'ECE', email: 'r@example.com', marks: 84 }
  ];
  assert.equal(searchStudents(list, 'ananya').length, 1);
  assert.equal(searchStudents(list, 'ece').length, 1);
  assert.equal(searchStudents(list, '').length, 2);
});
