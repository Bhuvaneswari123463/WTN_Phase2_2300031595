import { Link, Outlet, Route, Routes, useNavigate, useParams } from 'react-router-dom';

const STUDENTS = [
  { id: 101, name: 'Ananya', department: 'CSE', marks: 91 },
  { id: 102, name: 'Ravi', department: 'ECE', marks: 84 },
  { id: 103, name: 'Meera', department: 'IT', marks: 95 }
];

function StudentsLayout() {
  return (
    <div>
      <h2>Students Directory (Nested Route)</h2>
      <ul>
        {STUDENTS.map((s) => (
          <li key={s.id}>
            <Link to={`/students/${s.id}`}>{s.name} (#{s.id})</Link>
          </li>
        ))}
      </ul>
      <Outlet />
    </div>
  );
}

function StudentDetail() {
  const { id } = useParams();
  const navigate = useNavigate();
  const student = STUDENTS.find((s) => s.id === Number(id));
  if (!student) return <p>Student #{id} not found.</p>;
  return (
    <div style={{ padding: '1rem', background: '#f1f5f9', borderRadius: 8 }}>
      <h3>Dynamic Route: Student #{student.id}</h3>
      <p>{student.name} — {student.department} — Marks: {student.marks}</p>
      <button onClick={() => navigate('/students')}>Back to Directory</button>
    </div>
  );
}

export default function App() {
  return (
    <main style={{ maxWidth: 760, margin: '2rem auto', fontFamily: 'system-ui, sans-serif' }}>
      <h1>Exercise 21: Nested &amp; Dynamic Routing</h1>
      <nav style={{ display: 'flex', gap: '1rem', marginBottom: '1rem' }}>
        <Link to="/">Home</Link>
        <Link to="/students">Students</Link>
      </nav>
      <Routes>
        <Route path="/" element={<p>Select Students to test nested and dynamic routing.</p>} />
        <Route path="/students" element={<StudentsLayout />}>
          <Route index element={<p>Choose a student above to view details.</p>} />
          <Route path=":id" element={<StudentDetail />} />
        </Route>
      </Routes>
    </main>
  );
}
