import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { bootstrapApplication } from '@angular/platform-browser';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <main>
      <h1>Exercise 26: Angular Directives &amp; Pipes</h1>

      <section>
        <h2>Department Filter (&#64;if, &#64;for, &#64;switch)</h2>
        <select [(ngModel)]="selectedDept">
          <option value="ALL">All Departments</option>
          <option value="CSE">CSE</option>
          <option value="ECE">ECE</option>
          <option value="IT">IT</option>
        </select>

        @if (filteredStudents.length === 0) {
          <p class="error">No students found.</p>
        } @else {
          @for (s of filteredStudents; track s.id) {
            <div class="card" [ngClass]="{ good: s.marks >= 75 }" [ngStyle]="{ borderLeft: '4px solid #12658a' }">
              <h3>{{ s.name | uppercase }} ({{ s.department | lowercase }})</h3>
              <p>Score: {{ s.marks | number:'1.1-1' }} | Scholarship: {{ s.fee | currency:'INR' }} | Joined: {{ s.joined | date:'mediumDate' }}</p>
              @switch (true) {
                @case (s.marks >= 90) { <span>Grade: Distinction</span> }
                @case (s.marks >= 75) { <span>Grade: First Class</span> }
                @default { <span>Grade: Pass</span> }
              }
            </div>
          }
        }
      </section>

      <section>
        <h2>Traditional Structural Directives (*ngIf, *ngFor, *ngSwitch)</h2>
        <p *ngIf="showLegacy">Legacy *ngIf is active.</p>
        <ul>
          <li *ngFor="let s of students">{{ s.name }} — {{ s.department }}</li>
        </ul>
      </section>
    </main>
  `
})
export class AppComponent {
  selectedDept = 'ALL';
  showLegacy = true;
  students = [
    { id: 101, name: 'Ananya', department: 'CSE', marks: 91, fee: 15000, joined: new Date(2026, 0, 15) },
    { id: 102, name: 'Ravi', department: 'ECE', marks: 84, fee: 10000, joined: new Date(2026, 1, 10) },
    { id: 103, name: 'Meera', department: 'IT', marks: 95, fee: 20000, joined: new Date(2026, 2, 5) }
  ];

  get filteredStudents() {
    return this.selectedDept === 'ALL'
      ? this.students
      : this.students.filter((s) => s.department === this.selectedDept);
  }
}

bootstrapApplication(AppComponent).catch((err) => console.error(err));
