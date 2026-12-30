import { useState } from 'react';
import { calculateMarksSummary, filterStudents } from './logic.js';

function StudentCard({ studentId, studentName, department, marks }) {
  return (
    <div style={{ border: '1px solid #cbd5e1', borderRadius: 8, padding: '0.75rem' }}>
      <strong>{studentName}</strong> (#{studentId}) — {department} — Marks: {marks}
    </div>
  );
}

const INITIAL_STUDENTS = [
  { studentId: 101, studentName: 'Ananya', department: 'CSE', marks: 91 },
  { studentId: 102, studentName: 'Ravi', department: 'ECE', marks: 84 },
  { studentId: 103, studentName: 'Meera', department: 'IT', marks: 95 }
];

export default function App() {
  const [count, setCount] = useState(0);
  const [scores, setScores] = useState([80, 85, 90]);
  const [query, setQuery] = useState('');

  const summary = calculateMarksSummary(scores);
  const filtered = filterStudents(INITIAL_STUDENTS, query);

  const updateScore = (idx, value) => {
    const next = [...scores];
    next[idx] = Number(value);
    setScores(next);
  };

  return (
    <main style={{ maxWidth: 800, margin: '2rem auto', fontFamily: 'system-ui, sans-serif', display: 'grid', gap: '1.5rem' }}>
      <h1>Exercise 16: React Props &amp; State</h1>

      <section>
        <h2>1. StudentCard via Props</h2>
        <StudentCard studentId={101} studentName="Ananya" department="CSE" marks={91} />
      </section>

      <section>
        <h2>2. Counter using useState</h2>
        <p>Count: <strong>{count}</strong></p>
        <button onClick={() => setCount((c) => c + 1)}>Increment</button>{' '}
        <button onClick={() => setCount((c) => c - 1)}>Decrement</button>{' '}
        <button onClick={() => setCount(0)}>Reset</button>
      </section>

      <section>
        <h2>3. Marks Calculator</h2>
        {scores.map((val, i) => (
          <label key={i} style={{ marginRight: '1rem' }}>
            Subject {i + 1}:{' '}
            <input type="number" min="0" max="100" value={val} onChange={(e) => updateScore(i, e.target.value)} />
          </label>
        ))}
        <p>Total: <strong>{summary.total}</strong> | Average: <strong>{summary.average}</strong> | Result: <strong>{summary.status}</strong></p>
      </section>

      <section>
        <h2>4. Student Search using State</h2>
        <input
          placeholder="Search by name, department, or ID..."
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          style={{ width: '100%', padding: '0.5rem', marginBottom: '0.75rem' }}
        />
        <div style={{ display: 'grid', gap: '0.5rem' }}>
          {filtered.map((s) => (
            <StudentCard key={s.studentId} {...s} />
          ))}
        </div>
      </section>
    </main>
  );
}
