import { useEffect, useState } from 'react';
import { createStudent, deleteStudent, fetchStudents, searchStudents, updateStudent } from './api.js';

const DEMO_DATA = [
  { studentId: 101, studentName: 'Ananya', department: 'CSE', email: 'ananya@example.com', marks: 91 },
  { studentId: 102, studentName: 'Ravi', department: 'ECE', email: 'ravi@example.com', marks: 84 }
];

export default function App() {
  const [students, setStudents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [query, setQuery] = useState('');
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState({ studentName: '', department: 'CSE', email: '', marks: 80 });

  useEffect(() => {
    fetchStudents()
      .then((data) => { setStudents(data); setError(''); })
      .catch(() => {
        setStudents(DEMO_DATA);
        setError('Backend offline — displaying local demo records. Start Spring Boot on port 8080 for live CRUD.');
      })
      .finally(() => setLoading(false));
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    try {
      if (editingId) {
        const updated = await updateStudent(editingId, form);
        setStudents((prev) => prev.map((s) => (s.studentId === editingId ? updated : s)));
        setEditingId(null);
      } else {
        const created = await createStudent(form);
        setStudents((prev) => [...prev, created]);
      }
      setForm({ studentName: '', department: 'CSE', email: '', marks: 80 });
    } catch {
      const localRecord = { ...form, studentId: editingId || Date.now() };
      setStudents((prev) =>
        editingId ? prev.map((s) => (s.studentId === editingId ? localRecord : s)) : [...prev, localRecord]
      );
      setEditingId(null);
    }
  };

  const handleDelete = async (id) => {
    try {
      await deleteStudent(id);
    } catch {
      // Fallback for offline demo
    }
    setStudents((prev) => prev.filter((s) => s.studentId !== id));
  };

  const visible = searchStudents(students, query);

  return (
    <main style={{ maxWidth: 860, margin: '2rem auto', fontFamily: 'system-ui, sans-serif' }}>
      <h1>Exercise 22: React Student Management &amp; REST Integration</h1>
      {loading && <p>Loading students...</p>}
      {error && <p style={{ color: '#b45309', background: '#fef3c7', padding: '0.5rem 0.75rem', borderRadius: 6 }}>{error}</p>}

      <form onSubmit={handleSubmit} style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap', marginBottom: '1rem' }}>
        <input placeholder="Name" required value={form.studentName} onChange={(e) => setForm({ ...form, studentName: e.target.value })} />
        <input placeholder="Department" required value={form.department} onChange={(e) => setForm({ ...form, department: e.target.value })} />
        <input placeholder="Email" type="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
        <input placeholder="Marks" type="number" min="0" max="100" required value={form.marks} onChange={(e) => setForm({ ...form, marks: Number(e.target.value) })} />
        <button type="submit">{editingId ? 'Update Student' : 'Register Student'}</button>
      </form>

      <input placeholder="Search students..." value={query} onChange={(e) => setQuery(e.target.value)} style={{ marginBottom: '1rem', padding: '0.4rem', width: '100%' }} />

      <table border="1" cellPadding="8" style={{ borderCollapse: 'collapse', width: '100%' }}>
        <thead><tr><th>ID</th><th>Name</th><th>Dept</th><th>Email</th><th>Marks</th><th>Actions</th></tr></thead>
        <tbody>
          {visible.map((s) => (
            <tr key={s.studentId}>
              <td>{s.studentId}</td><td>{s.studentName}</td><td>{s.department}</td><td>{s.email}</td><td>{s.marks}</td>
              <td>
                <button onClick={() => { setEditingId(s.studentId); setForm(s); }}>Edit</button>{' '}
                <button onClick={() => handleDelete(s.studentId)}>Delete</button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </main>
  );
}
