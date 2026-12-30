export function validateStudentForm(data) {
  const errors = {};
  if (!data.studentName?.trim()) errors.studentName = 'Student Name is required';
  if (!data.rollNumber?.trim()) {
    errors.rollNumber = 'Roll Number is required';
  } else if (!/^[A-Za-z0-9-]{4,15}$/.test(data.rollNumber.trim())) {
    errors.rollNumber = 'Roll Number must be 4-15 alphanumeric characters';
  }
  if (!data.email?.trim()) {
    errors.email = 'Email is required';
  } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(data.email.trim())) {
    errors.email = 'Valid email is required';
  }
  if (!data.department?.trim()) errors.department = 'Department is required';
  if (!data.gender?.trim()) errors.gender = 'Gender is required';
  return errors;
}
