import { HttpClient, provideHttpClient } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { bootstrapApplication } from '@angular/platform-browser';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [FormsModule, ReactiveFormsModule],
  template: `
    <main>
      <h1>Exercise 31: Angular Template-Driven &amp; Reactive Forms</h1>

      <section>
        <h2>1. Template-Driven Form</h2>
        <form #tplForm="ngForm" (ngSubmit)="submitTemplate(tplForm.value)">
          <label>Name: <input name="name" [(ngModel)]="tplModel.name" required minlength="2" /></label>
          <label>Email: <input name="email" [(ngModel)]="tplModel.email" required email /></label>
          <button type="submit" [disabled]="tplForm.invalid">Submit Template Form</button>
        </form>
        @if (tplMessage) { <p class="good">{{ tplMessage }}</p> }
      </section>

      <section>
        <h2>2. Reactive Form with Validations</h2>
        <form [formGroup]="reactiveForm" (ngSubmit)="submitReactive()">
          <label>
            Student Name:
            <input formControlName="studentName" />
            @if (reactiveForm.controls.studentName.touched && reactiveForm.controls.studentName.invalid) {
              <span class="error">Required (min 2 characters)</span>
            }
          </label>
          <label>
            Department (2-6 uppercase letters):
            <input formControlName="department" />
            @if (reactiveForm.controls.department.touched && reactiveForm.controls.department.invalid) {
              <span class="error">Must be 2-6 uppercase letters</span>
            }
          </label>
          <label>
            Email:
            <input formControlName="email" />
            @if (reactiveForm.controls.email.touched && reactiveForm.controls.email.invalid) {
              <span class="error">Valid email is required</span>
            }
          </label>
          <label>
            Marks (0-100):
            <input type="number" formControlName="marks" />
            @if (reactiveForm.controls.marks.touched && reactiveForm.controls.marks.invalid) {
              <span class="error">Marks must be between 0 and 100</span>
            }
          </label>
          <button type="submit" [disabled]="reactiveForm.invalid">Submit to REST API</button>
        </form>
        @if (reactiveMessage) { <p class="good">{{ reactiveMessage }}</p> }
      </section>
    </main>
  `
})
export class AppComponent {
  private readonly fb = inject(FormBuilder);
  private readonly http = inject(HttpClient);

  tplModel = { name: '', email: '' };
  tplMessage = '';
  reactiveMessage = '';

  reactiveForm = this.fb.nonNullable.group({
    studentName: ['', [Validators.required, Validators.minLength(2)]],
    department: ['CSE', [Validators.required, Validators.pattern(/^[A-Z]{2,6}$/)]],
    email: ['', [Validators.required, Validators.email]],
    marks: [85, [Validators.required, Validators.min(0), Validators.max(100)]]
  });

  submitTemplate(val: unknown): void {
    this.tplMessage = `Template form submitted: ${JSON.stringify(val)}`;
  }

  submitReactive(): void {
    if (this.reactiveForm.invalid) return;
    const payload = this.reactiveForm.getRawValue();
    this.http.post('http://localhost:8080/students', payload).subscribe({
      next: () => { this.reactiveMessage = 'Submitted to Spring Boot API!'; },
      error: () => { this.reactiveMessage = `Validated locally (API offline): ${JSON.stringify(payload)}`; }
    });
  }
}

bootstrapApplication(AppComponent, { providers: [provideHttpClient()] }).catch((err) => console.error(err));
