/**
 * Welcome component displaying student information.
 */
export default function Welcome({ student }) {
  return (
    <div className="welcome-card">
      <h2>Welcome to Wipro TalentNext Student Portal</h2>
      <p><strong>Student Name:</strong> {student.name}</p>
      <p><strong>Roll Number:</strong> {student.rollNumber}</p>
      <p><strong>Department:</strong> {student.department}</p>
      <p><strong>Email:</strong> {student.email}</p>
    </div>
  );
}
