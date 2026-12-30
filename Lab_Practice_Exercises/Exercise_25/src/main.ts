import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { bootstrapApplication } from '@angular/platform-browser';

@Component({
  selector: 'app-student',
  standalone: true,
  imports: [FormsModule],
  template: `
    <section>
      <h2>Student Profile (Data Binding)</h2>
      <!-- Interpolation -->
      <p><strong>Student Name:</strong> {{ studentName }}</p>
      <p><strong>Department:</strong> {{ department }}</p>
      <p><strong>Marks:</strong> {{ marks }}</p>

      <!-- Property Binding -->
      <button [disabled]="isLocked" (click)="incrementMarks()">Bonus +1 Mark (Event Binding)</button>
      <button (click)="isLocked = !isLocked">{{ isLocked ? 'Unlock' : 'Lock' }} Editing</button>

      <!-- Two-way Binding using ngModel -->
      <div style="margin-top:16px">
        <label>Edit Name (ngModel): <input [(ngModel)]="studentName" /></label>
        <label>Edit Department (ngModel): <input [(ngModel)]="department" /></label>
      </div>
    </section>
  `
})
export class StudentComponent {
  studentName = 'Ananya';
  department = 'CSE';
  marks = 91;
  isLocked = false;

  incrementMarks(): void {
    if (this.marks < 100) this.marks += 1;
  }
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [StudentComponent],
  template: `<main><h1>Exercise 25: Angular Components &amp; Data Binding</h1><app-student /></main>`
})
export class AppComponent {}

bootstrapApplication(AppComponent).catch((err) => console.error(err));
