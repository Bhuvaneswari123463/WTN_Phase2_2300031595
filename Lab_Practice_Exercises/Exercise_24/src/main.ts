import { Component } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';

@Component({
  selector: 'app-header',
  standalone: true,
  template: `<header style="background:#172e46;color:#fff;padding:16px"><h1>Student Management — Angular CLI</h1></header>`
})
export class HeaderComponent {}

@Component({
  selector: 'app-footer',
  standalone: true,
  template: `<footer>&copy; 2026 Wipro TalentNext Phase 2</footer>`
})
export class FooterComponent {}

@Component({
  selector: 'app-home',
  standalone: true,
  template: `<section><h2>Home</h2><p>Welcome to Exercise 24: Angular Overview and Angular CLI.</p></section>`
})
export class HomeComponent {}

@Component({
  selector: 'app-student',
  standalone: true,
  template: `<section><h2>Student</h2><p>Student: Ananya | Department: CSE | Marks: 91</p></section>`
})
export class StudentComponent {}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [HeaderComponent, FooterComponent, HomeComponent, StudentComponent],
  template: `
    <app-header />
    <main>
      <app-home />
      <app-student />
    </main>
    <app-footer />
  `
})
export class AppComponent {}

bootstrapApplication(AppComponent).catch((err) => console.error(err));
