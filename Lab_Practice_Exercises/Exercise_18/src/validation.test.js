import test from 'node:test';
import assert from 'node:assert/strict';
import { validateStudentForm } from './validation.js';

test('validateStudentForm catches missing and invalid fields', () => {
  const errors = validateStudentForm({
    studentName: '',
    rollNumber: '12',
    email: 'invalid-email',
    department: '',
    gender: ''
  });
  assert.ok(errors.studentName);
  assert.ok(errors.rollNumber);
  assert.ok(errors.email);
  assert.ok(errors.department);
  assert.ok(errors.gender);
});

test('validateStudentForm accepts valid student registration data', () => {
  const errors = validateStudentForm({
    studentName: 'Ananya',
    rollNumber: '2200031595',
    email: 'ananya@example.com',
    department: 'CSE',
    gender: 'Female'
  });
  assert.deepEqual(errors, {});
});
