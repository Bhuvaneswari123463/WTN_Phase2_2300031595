import StudentCard from './StudentCard.jsx';

export default function StudentList({ students, onSelect }) {
  return (
    <section>
      <h2>Student Records ({students.length})</h2>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '1rem' }}>
        {students.map((student) => (
          <StudentCard key={student.studentId} student={student} onSelect={onSelect} />
        ))}
      </div>
    </section>
  );
}
