export default function StudentCard({ student, onSelect }) {
  return (
    <div style={{ border: '1px solid #cbd5e1', borderRadius: 8, padding: '1rem', background: '#fff' }}>
      <h3 style={{ marginTop: 0 }}>{student.studentName}</h3>
      <p><strong>ID:</strong> {student.studentId}</p>
      <p><strong>Department:</strong> {student.department}</p>
      <p><strong>Marks:</strong> {student.marks}</p>
      <button onClick={() => onSelect(student)}>View Details</button>
    </div>
  );
}
