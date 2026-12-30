import { Link, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './AuthContext.jsx';

function ProtectedRoute({ children }) {
  const { user } = useAuth();
  return user ? children : <Navigate to="/login" replace />;
}

function LoginPage() {
  const { login } = useAuth();
  return (
    <div>
      <h2>Sign In</h2>
      <button onClick={() => login('ananya')}>Sign in as Ananya</button>
    </div>
  );
}

function StudentDashboard() {
  const { user, logout } = useAuth();
  return (
    <div>
      <h2>Protected Student Dashboard</h2>
      <p>Welcome, <strong>{user.username}</strong> ({user.role})</p>
      <button onClick={logout}>Logout</button>
    </div>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <div style={{ maxWidth: 800, margin: '2rem auto', fontFamily: 'system-ui, sans-serif' }}>
        <h1>Exercise 20: Context API &amp; React Router</h1>
        <nav style={{ display: 'flex', gap: '1rem', marginBottom: '1.5rem' }}>
          <Link to="/">Home</Link>
          <Link to="/student">Student</Link>
          <Link to="/courses">Courses</Link>
          <Link to="/about">About</Link>
          <Link to="/dashboard">Dashboard (Protected)</Link>
        </nav>
        <Routes>
          <Route path="/" element={<div><h2>Home</h2><p>Welcome to Wipro TalentNext Portal.</p></div>} />
          <Route path="/student" element={<div><h2>Student</h2><p>Student directory overview.</p></div>} />
          <Route path="/courses" element={<div><h2>Courses</h2><p>Spring Boot, React JS, Angular.</p></div>} />
          <Route path="/about" element={<div><h2>About</h2><p>WTN Phase 2 Lab Practice.</p></div>} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/dashboard" element={<ProtectedRoute><StudentDashboard /></ProtectedRoute>} />
        </Routes>
      </div>
    </AuthProvider>
  );
}
