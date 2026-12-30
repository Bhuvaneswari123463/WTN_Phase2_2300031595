import { HttpClient, provideHttpClient } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { bootstrapApplication } from '@angular/platform-browser';
import { ActivatedRoute, Router, RouterLink, RouterOutlet, Routes, provideRouter } from '@angular/router';

interface Student {
  studentId: number;
  studentName: string;
  department: string;
  email: string;
  marks: number;
}

const API_URL = 'http://localhost:8080/students';

@Component({
  selector: 'app-home',
  standalone: true,
  template: `<section><h2>Home</h2><p>Exercise 30: Angular Routing &amp; HttpClient REST Integration.</p></section>`
})
export class HomeComponent {}

@Component({
  selector: 'app-students',
  standalone: true,
  imports: [RouterLink],
  template: `
    <section>
      <h2>Students List</h2>
      @if (loading) { <p>Loading from REST API...</p> }
      @if (error) { <p class="error">{{ error }}</p> }
      <ul>
        @for (s of students; track s.studentId) {
          <li><a [routerLink]="['/students', s.studentId]">{{ s.studentName }} ({{ s.department }})</a></li>
        }
      </ul>
    </section>
  `
})
export class StudentsComponent implements OnInit {
  private readonly http = inject(HttpClient);
  students: Student[] = [];
  loading = true;
  error = '';

  ngOnInit(): void {
    this.http.get<Student[]>(API_URL).subscribe({
      next: (data) => { this.students = data; this.loading = false; },
      error: () => {
        this.error = 'Backend offline on port 8080 — showing sample records.';
        this.students = [
          { studentId: 101, studentName: 'Ananya', department: 'CSE', email: 'ananya@example.com', marks: 91 },
          { studentId: 102, studentName: 'Ravi', department: 'ECE', email: 'ravi@example.com', marks: 84 }
        ];
        this.loading = false;
      }
    });
  }
}

@Component({
  selector: 'app-student-detail',
  standalone: true,
  template: `<section><h2>Student #{{ id }}</h2><p>Dynamic route parameter id = {{ id }}</p></section>`
})
export class StudentDetailComponent {
  private readonly route = inject(ActivatedRoute);
  id = this.route.snapshot.paramMap.get('id');
}

@Component({
  selector: 'app-add-student',
  standalone: true,
  imports: [FormsModule],
  template: `
    <section>
      <h2>Add Student</h2>
      <form (ngSubmit)="submit()">
        <label>Name: <input [(ngModel)]="studentName" name="studentName" required /></label>
        <label>Department: <input [(ngModel)]="department" name="department" required /></label>
        <label>Email: <input [(ngModel)]="email" name="email" required /></label>
        <label>Marks: <input type="number" [(ngModel)]="marks" name="marks" required /></label>
        <button type="submit">Submit to API</button>
      </form>
    </section>
  `
})
export class AddStudentComponent {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  studentName = '';
  department = 'CSE';
  email = '';
  marks = 85;

  submit(): void {
    this.http.post(API_URL, {
      studentName: this.studentName,
      department: this.department,
      email: this.email,
      marks: this.marks
    }).subscribe({
      next: () => this.router.navigate(['/students']),
      error: () => this.router.navigate(['/students'])
    });
  }
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterLink, RouterOutlet],
  template: `
    <main>
      <h1>Exercise 30: Routing &amp; REST API Integration</h1>
      <nav style="display:flex;gap:12px;margin-bottom:16px">
        <a routerLink="/home">Home</a>
        <a routerLink="/students">Students</a>
        <a routerLink="/add-student">Add Student</a>
      </nav>
      <router-outlet />
    </main>
  `
})
export class AppComponent {}

const routes: Routes = [
  { path: '', redirectTo: 'home', pathMatch: 'full' },
  { path: 'home', component: HomeComponent },
  { path: 'students', component: StudentsComponent },
  { path: 'students/:id', component: StudentDetailComponent },
  { path: 'add-student', component: AddStudentComponent }
];

bootstrapApplication(AppComponent, {
  providers: [provideRouter(routes), provideHttpClient()]
}).catch((err) => console.error(err));
