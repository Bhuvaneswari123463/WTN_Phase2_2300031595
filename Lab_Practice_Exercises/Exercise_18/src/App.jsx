import { useRef, useState } from 'react';
import { validateStudentForm } from './validation.js';

function ControlledRegistrationForm({ onSubmitted }) {
  const [form, setForm] = useState({
    studentName: '',
    rollNumber: '',
    email: '',
    department: 'CSE',
    gender: 'Female'
  });
  const [errors, setErrors] = useState({});

  const handleSubmit = (e) => {
    e.preventDefault();
    const errs = validateStudentForm(form);
    setErrors(errs);
    if (Object.keys(errs).length === 0) {
      onSubmitted(form);
    }
  };

  return (
    <form onSubmit={handleSubmit} style={{ display: 'grid', gap: '0.75rem', padding: '1rem', border: '1px solid #cbd5e1', borderRadius: 8 }}>
      <h2>Controlled Student Registration Form</h2>
      <label>
        Student Name:
        <input value={form.studentName} onChange={(e) => setForm({ ...form, studentName: e.target.value })} />
        {errors.studentName && <span style={{ color: 'crimson' }}> {errors.studentName}</span>}
      </label>
      <label>
        Roll Number:
        <input value={form.rollNumber} onChange={(e) => setForm({ ...form, rollNumber: e.target.value })} />
        {errors.rollNumber && <span style={{ color: 'crimson' }}> {errors.rollNumber}</span>}
      </label>
      <label>
        Email:
        <input value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
        {errors.email && <span style={{ color: 'crimson' }}> {errors.email}</span>}
      </label>
      <label>
        Department:
        <select value={form.department} onChange={(e) => setForm({ ...form, department: e.target.value })}>
          <option value="CSE">CSE</option>
          <option value="ECE">ECE</option>
          <option value="IT">IT</option>
        </select>
      </label>
      <div>
        Gender:{' '}
        <label><input type="radio" name="gender" value="Female" checked={form.gender === 'Female'} onChange={(e) => setForm({ ...form, gender: e.target.value })} /> Female</label>{' '}
        <label><input type="radio" name="gender" value="Male" checked={form.gender === 'Male'} onChange={(e) => setForm({ ...form, gender: e.target.value })} /> Male</label>
      </div>
      <button type="submit">Register Student</button>
    </form>
  );
}

function UncontrolledQuickNote() {
  const noteRef = useRef(null);
  const [savedNote, setSavedNote] = useState('');

  const handleSave = (e) => {
    e.preventDefault();
    setSavedNote(noteRef.current?.value || '');
  };

  return (
    <form onSubmit={handleSave} style={{ padding: '1rem', border: '1px solid #cbd5e1', borderRadius: 8 }}>
      <h2>Uncontrolled Component (useRef)</h2>
      <input ref={noteRef} defaultValue="Lab Note" />{' '}
      <button type="submit">Read Uncontrolled Value</button>
      {savedNote && <p>Read from DOM ref: <strong>{savedNote}</strong></p>}
    </form>
  );
}

export default function App() {
  const [submittedStudent, setSubmittedStudent] = useState(null);

  return (
    <main style={{ maxWidth: 760, margin: '2rem auto', fontFamily: 'system-ui, sans-serif', display: 'grid', gap: '1.5rem' }}>
      <h1>Exercise 18: Composable Components &amp; Form Handling</h1>
      <ControlledRegistrationForm onSubmitted={setSubmittedStudent} />
      {submittedStudent && (
        <section style={{ padding: '1rem', background: '#ecfdf5', borderRadius: 8 }}>
          <h3>Submitted Student Details</h3>
          <p>Name: {submittedStudent.studentName} | Roll: {submittedStudent.rollNumber} | Email: {submittedStudent.email} | Dept: {submittedStudent.department} | Gender: {submittedStudent.gender}</p>
        </section>
      )}
      <UncontrolledQuickNote />
    </main>
  );
}
