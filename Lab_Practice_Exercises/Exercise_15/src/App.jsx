import { useState } from 'react';
import Header from './components/Header.jsx';
import Footer from './components/Footer.jsx';
import StudentList from './components/StudentList.jsx';
import StudentDetails from './components/StudentDetails.jsx';

const SAMPLE_STUDENTS = [
  { studentId: 101, studentName: 'Ananya', department: 'CSE', email: 'ananya@example.com', marks: 91 },
  { studentId: 102, studentName: 'Ravi', department: 'ECE', email: 'ravi@example.com', marks: 84 },
  { studentId: 103, studentName: 'Meera', department: 'IT', email: 'meera@example.com', marks: 95 },
  { studentId: 104, studentName: 'Kiran', department: 'EEE', email: 'kiran@example.com', marks: 76 },
  { studentId: 105, studentName: 'Divya', department: 'CSE', email: 'divya@example.com', marks: 88 }
];

export default function App() {
  const [selected, setSelected] = useState(SAMPLE_STUDENTS[0]);

  return (
    <div style={{ fontFamily: 'system-ui, sans-serif', minHeight: '100vh', display: 'flex', flexDirection: 'column' }}>
      <Header />
      <main style={{ maxWidth: 960, width: '100%', margin: '1.5rem auto', padding: '0 1rem', flex: 1 }}>
        <StudentList students={SAMPLE_STUDENTS} onSelect={setSelected} />
        <StudentDetails student={selected} />
      </main>
      <Footer />
    </div>
  );
}
