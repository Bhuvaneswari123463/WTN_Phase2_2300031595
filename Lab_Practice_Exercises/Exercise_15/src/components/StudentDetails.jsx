export default function StudentDetails({ student }) {
  if (!student) {
    return <p>Select a student card to view detailed information.</p>;
  }
  return (
    <aside style={{ marginTop: '1.5rem', padding: '1rem', background: '#f1f5f9', borderRadius: 8 }}>
      <h3>Selected Student Details</h3>
      <p><strong>ID:</strong> {student.studentId}</p>
      <p><strong>Name:</strong> {student.studentName}</p>
      <p><strong>Department:</strong> {student.department}</p>
      <p><strong>Email:</strong> {student.email}</p>
      <p><strong>Marks:</strong> {student.marks}</p>
    </aside>
  );
}
