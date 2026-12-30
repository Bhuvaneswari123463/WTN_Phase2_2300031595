import {
  AfterContentChecked, AfterContentInit, AfterViewChecked, AfterViewInit,
  Component, DoCheck, Input, OnChanges, OnDestroy, OnInit, SimpleChanges
} from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';

@Component({
  selector: 'app-lifecycle-child',
  standalone: true,
  template: `
    <div class="card">
      <h3>Lifecycle Observer (Student: {{ studentName }})</h3>
      <p>Records loaded in ngOnInit: {{ records.length }}</p>
      <ul>
        @for (event of logs; track $index) {
          <li>{{ event }}</li>
        }
      </ul>
    </div>
  `
})
export class LifecycleChildComponent implements
  OnChanges, OnInit, DoCheck, AfterContentInit, AfterContentChecked, AfterViewInit, AfterViewChecked, OnDestroy {

  @Input() studentName = 'Ananya';
  records: string[] = [];
  logs: string[] = [];

  private record(hook: string): void {
    console.log(`[Lifecycle] ${hook}`);
    this.logs = [...this.logs.slice(-7), hook];
  }

  ngOnChanges(changes: SimpleChanges): void {
    this.record(`ngOnChanges: ${Object.keys(changes).join(', ')}`);
  }

  ngOnInit(): void {
    this.records = ['Ananya (CSE)', 'Ravi (ECE)'];
    this.record('ngOnInit: loaded student records');
  }

  ngDoCheck(): void { console.log('[Lifecycle] ngDoCheck'); }
  ngAfterContentInit(): void { this.record('ngAfterContentInit'); }
  ngAfterContentChecked(): void { console.log('[Lifecycle] ngAfterContentChecked'); }
  ngAfterViewInit(): void { this.record('ngAfterViewInit'); }
  ngAfterViewChecked(): void { console.log('[Lifecycle] ngAfterViewChecked'); }
  ngOnDestroy(): void { console.log('[Lifecycle] ngOnDestroy: cleanup completed'); }
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [LifecycleChildComponent],
  template: `
    <main>
      <h1>Exercise 28: Angular Lifecycle Methods</h1>
      <button (click)="visible = !visible">{{ visible ? 'Destroy' : 'Create' }} Component</button>
      <button (click)="name = name === 'Ananya' ? 'Meera' : 'Ananya'">Change Input Name</button>
      @if (visible) {
        <app-lifecycle-child [studentName]="name" />
      }
    </main>
  `
})
export class AppComponent {
  visible = true;
  name = 'Ananya';
}

bootstrapApplication(AppComponent).catch((err) => console.error(err));
