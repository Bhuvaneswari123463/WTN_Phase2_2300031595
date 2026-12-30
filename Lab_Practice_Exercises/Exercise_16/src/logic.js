export function calculateMarksSummary(scores) {
  const valid = scores.map((n) => Number(n) || 0);
  const total = valid.reduce((sum, n) => sum + n, 0);
  const average = valid.length ? Number((total / valid.length).toFixed(2)) : 0;
  const status = valid.every((n) => n >= 35) && average >= 40 ? 'PASS' : 'FAIL';
  return { total, average, status };
}

export function filterStudents(students, query) {
  const q = query.trim().toLowerCase();
  if (!q) return students;
  return students.filter(
    (s) =>
      s.studentName.toLowerCase().includes(q) ||
      s.department.toLowerCase().includes(q) ||
      String(s.studentId).includes(q)
  );
}
