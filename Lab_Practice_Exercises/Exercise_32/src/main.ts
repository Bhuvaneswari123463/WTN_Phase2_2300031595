import "zone.js";
import {bootstrapApplication} from '@angular/platform-browser';
import {provideRouter,Routes} from '@angular/router';
import {provideHttpClient} from '@angular/common/http';
import {AppComponent,HomeComponent,StudentListComponent,StudentProfileComponent,RegistrationComponent,LabComponent} from './app/components';
const routes:Routes=[
 {path:'',redirectTo:'home',pathMatch:'full'},
 {path:'home',component:HomeComponent},{path:'students',component:StudentListComponent},
 {path:'students/:id',component:StudentProfileComponent},{path:'add-student',component:RegistrationComponent},
 {path:'edit-student/:id',component:RegistrationComponent},{path:'labs',component:LabComponent},
 {path:'**',redirectTo:'home'}];
bootstrapApplication(AppComponent,{providers:[provideRouter(routes),provideHttpClient()]}).catch(console.error);
