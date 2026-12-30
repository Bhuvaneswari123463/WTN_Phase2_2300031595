import Welcome from './components/Welcome.jsx';

export default function App() {
  const studentInfo = {
    name: 'Ananya',
    rollNumber: 'WTN-101',
    department: 'CSE',
    email: 'ananya@example.com'
  };

  return (
    <main className="container">
      <h1>Exercise 14: Introduction to React &amp; Vite</h1>
      <Welcome student={studentInfo} />
    </main>
  );
}
