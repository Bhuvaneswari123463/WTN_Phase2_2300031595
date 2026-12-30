import {Injectable, inject} from '@angular/core';import {HttpClient} from '@angular/common/http';import {Observable,of,throwError} from 'rxjs';
export interface Student{studentId:number;studentName:string;department:string;email:string;marks:number}
export const initialStudents:Student[]=[
 {studentId:101,studentName:'Ananya Rao',department:'CSE',email:'ananya@example.com',marks:91},
 {studentId:102,studentName:'Ravi Kumar',department:'ECE',email:'ravi@example.com',marks:82},
 {studentId:103,studentName:'Meera Shah',department:'CSE',email:'meera@example.com',marks:95},
 {studentId:104,studentName:'Arjun Patel',department:'MECH',email:'arjun@example.com',marks:76},
 {studentId:105,studentName:'Diya Reddy',department:'IT',email:'diya@example.com',marks:88}
];
@Injectable({providedIn:'root'}) export class StudentService{
 private readonly http=inject(HttpClient);private readonly api='http://localhost:8080/students';private rows=initialStudents.map(x=>({...x}));
 readonly demo=new URLSearchParams(window.location.search).get('demo')==='1';
 getStudents():Observable<Student[]>{return this.demo?of(this.rows.map(x=>({...x}))):this.http.get<Student[]>(this.api);}
 getStudentById(id:number):Observable<Student>{if(!this.demo)return this.http.get<Student>(this.api+'/'+id);const s=this.rows.find(x=>x.studentId===id);return s?of({...s}):throwError(()=>new Error('Student not found'));}
 addStudent(s:Student):Observable<Student>{if(!this.demo)return this.http.post<Student>(this.api,s);if(this.rows.some(x=>x.studentId===s.studentId))return throwError(()=>new Error('Duplicate student ID'));this.rows.push({...s});return of(s);}
 updateStudent(id:number,s:Student):Observable<Student>{if(!this.demo)return this.http.put<Student>(this.api+'/'+id,s);const i=this.rows.findIndex(x=>x.studentId===id);if(i<0)return throwError(()=>new Error('Student not found'));this.rows[i]={...s,studentId:id};return of(this.rows[i]);}
 deleteStudent(id:number):Observable<void>{if(!this.demo)return this.http.delete<void>(this.api+'/'+id);this.rows=this.rows.filter(x=>x.studentId!==id);return of(undefined);}
}
