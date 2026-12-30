import { Component, EventEmitter, Input, Output } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';

export interface StudentItem {
  id: number;
  name: string;
  department: string;
  marks: number;
}

@Component({
  selector: 'app-student-card',
  standalone: true,
  template: `
    <div class="card">
      <h3>{{ student.name }}</h3>
      <p>ID: {{ student.id }} | Dept: {{ student.department }} | Marks: {{ student.marks }}</p>
      <button (click)="selected.emit(student)">Select Student</button>
    </div>
  `
})
export class StudentCardComponent {
  @Input({ required: true }) student!: StudentItem;
  @Output() selected = new EventEmitter<StudentItem>();
}

@Component({
  selector: 'app-parent',
  standalone: true,
  imports: [StudentCardComponent],
  template: `
    <section>
      <h2>Parent Component (&#64;Input &amp; &#64;Output)</h2>
      @if (activeStudent) {
        <p class="good">Selected from Child: <strong>{{ activeStudent.name }}</strong> ({{ activeStudent.department }})</p>
      }
      <div class="cards">
        @for (s of students; track s.id) {
          <app-student-card [student]="s" (selected)="onStudentSelected($event)" />
        }
      </div>
    </section>
  `
})
export class ParentComponent {
  students: StudentItem[] = [
    { id: 101, name: 'Ananya', department: 'CSE', marks: 91 },
    { id: 102, name: 'Ravi', department: 'ECE', marks: 84 },
    { id: 103, name: 'Meera', department: 'IT', marks: 95 }
  ];
  activeStudent: StudentItem | null = null;

  onStudentSelected(student: StudentItem): void {
    this.activeStudent = student;
  }
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [ParentComponent],
  template: `<main><h1>Exercise 27: Nested Components &amp; Communication</h1><app-parent /></main>`
})
export class AppComponent {}

bootstrapApplication(AppComponent).catch((err) => console.error(err));
