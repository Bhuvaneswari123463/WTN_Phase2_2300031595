# Exercise 28: Angular Lifecycle Methods

## Objective
Observe all 8 Angular component lifecycle hooks (`ngOnChanges`, `ngOnInit`, `ngDoCheck`, `ngAfterContentInit`, `ngAfterContentChecked`, `ngAfterViewInit`, `ngAfterViewChecked`, `ngOnDestroy`).

## Problem Statement
Load student records in `ngOnInit()`, track `@Input()` changes in `ngOnChanges()`, perform cleanup in `ngOnDestroy()`, and log execution via `console.log()`.

## Implementation Approach
- Implemented `LifecycleChildComponent` in `src/main.ts` with buttons to toggle component creation/destruction and mutate `@Input() studentName`.

## Steps to Execute
```powershell
npm install
npm run build
npm start
```

## Sample Input
Click `Change @Input Name` or `Destroy Component`.

## Verified Output
- `npm run build` (`ng build`) succeeded cleanly.
