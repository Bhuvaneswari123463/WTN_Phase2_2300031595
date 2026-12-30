import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { bootstrapApplication } from '@angular/platform-browser';
import { Student, StudentService } from './app/student.service';

@Component({
  selector: 'app-student',
  standalone: true,
  imports: [FormsModule],
  template: `
    <section>
      <h2>Student Service &amp; Dependency Injection</h2>
      <div class="formgrid">
        <input placeholder="Name" [(ngModel)]="newName" />
        <input placeholder="Department" [(ngModel)]="newDept" />
        <input placeholder="Email" [(ngModel)]="newEmail" />
        <input type="number" placeholder="Marks" [(ngModel)]="newMarks" />
        <button (click)="add()">Add Student</button>
      </div>
      <ul>
        @for (s of students; track s.studentId) {
          <li>
            <strong>{{ s.studentName }}</strong> (#{{ s.studentId }}) — {{ s.department }} — {{ s.marks }}
            <button (click)="remove(s.studentId)">Delete</button>
          </li>
        }
      </ul>
    </section>
  `
})
export class StudentComponent implements OnInit {
  private readonly studentService = inject(StudentService);
  students: Student[] = [];
  newName = '';
  newDept = 'CSE';
  newEmail = '';
  newMarks = 85;

  ngOnInit(): void {
    this.refresh();
  }

  refresh(): void {
    this.students = this.studentService.getStudents();
  }

  add(): void {
    if (!this.newName.trim()) return;
    this.studentService.addStudent({
      studentName: this.newName,
      department: this.newDept,
      email: this.newEmail || `${this.newName.toLowerCase()}@example.com`,
      marks: this.newMarks
    });
    this.newName = '';
    this.refresh();
  }

  remove(id: number): void {
    this.studentService.deleteStudent(id);
    this.refresh();
  }
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [StudentComponent],
  template: `<main><h1>Exercise 29: Angular Services &amp; DI</h1><app-student /></main>`
})
export class AppComponent {}

bootstrapApplication(AppComponent).catch((err) => console.error(err));
