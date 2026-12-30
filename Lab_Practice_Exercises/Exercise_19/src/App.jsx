import { withLogger } from './withLogger.jsx';

function StudentList({ items }) {
  return (
    <ul>
      {items.map((s) => (
        <li key={s.id}>{s.name} ({s.department})</li>
      ))}
    </ul>
  );
}

function CourseList({ items }) {
  return (
    <ul>
      {items.map((c) => (
        <li key={c.id}>{c.title} — {c.credits} credits</li>
      ))}
    </ul>
  );
}

const LoggedStudentList = withLogger(StudentList, 'StudentList');
const LoggedCourseList = withLogger(CourseList, 'CourseList');

function DataProvider({ items, render }) {
  return <div style={{ padding: '0.75rem', background: '#f8fafc', borderRadius: 8 }}>{render(items)}</div>;
}

export default function App() {
  const students = [{ id: 1, name: 'Ananya', department: 'CSE' }, { id: 2, name: 'Ravi', department: 'ECE' }];
  const courses = [{ id: 1, title: 'Spring Boot', credits: 4 }, { id: 2, title: 'React JS', credits: 3 }];

  return (
    <main style={{ maxWidth: 800, margin: '2rem auto', fontFamily: 'system-ui, sans-serif', display: 'grid', gap: '1.5rem' }}>
      <h1>Exercise 19: Higher Order Components &amp; Render Props</h1>

      <section>
        <h2>1. Higher Order Component (withLogger)</h2>
        <LoggedStudentList items={students} />
        <LoggedCourseList items={courses} />
      </section>

      <section>
        <h2>2. Render Props Pattern</h2>
        <DataProvider
          items={students}
          render={(list) => <p>Render Props received {list.length} students: {list.map((s) => s.name).join(', ')}</p>}
        />
      </section>

      <section>
        <h2>3. Comparison: Normal vs HOC vs Render Props</h2>
        <table border="1" cellPadding="8" style={{ borderCollapse: 'collapse', width: '100%' }}>
          <thead>
            <tr><th>Pattern</th><th>Strength</th><th>Trade-off</th></tr>
          </thead>
          <tbody>
            <tr><td>Normal Component</td><td>Simple, direct props and JSX</td><td>Cross-cutting logic is duplicated</td></tr>
            <tr><td>Higher Order Component</td><td>Reuses behavior across components (e.g. withLogger)</td><td>Adds wrapper nesting</td></tr>
            <tr><td>Render Props</td><td>Caller controls exact rendered UI</td><td>Nested callback syntax</td></tr>
          </tbody>
        </table>
      </section>
    </main>
  );
}
