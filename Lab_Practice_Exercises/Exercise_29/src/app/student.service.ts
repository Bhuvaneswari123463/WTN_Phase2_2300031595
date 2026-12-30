import { Injectable } from '@angular/core';

export interface Student {
  studentId: number;
  studentName: string;
  department: string;
  email: string;
  marks: number;
}

@Injectable({ providedIn: 'root' })
export class StudentService {
  private students: Student[] = [
    { studentId: 101, studentName: 'Ananya', department: 'CSE', email: 'ananya@example.com', marks: 91 },
    { studentId: 102, studentName: 'Ravi', department: 'ECE', email: 'ravi@example.com', marks: 84 }
  ];

  getStudents(): Student[] {
    return [...this.students];
  }

  getStudentById(id: number): Student | undefined {
    return this.students.find((s) => s.studentId === id);
  }

  addStudent(student: Omit<Student, 'studentId'>): Student {
    const nextId = this.students.length ? Math.max(...this.students.map((s) => s.studentId)) + 1 : 101;
    const created = { ...student, studentId: nextId };
    this.students = [...this.students, created];
    return created;
  }

  updateStudent(id: number, updated: Partial<Student>): void {
    this.students = this.students.map((s) => (s.studentId === id ? { ...s, ...updated } : s));
  }

  deleteStudent(id: number): void {
    this.students = this.students.filter((s) => s.studentId !== id);
  }
}
