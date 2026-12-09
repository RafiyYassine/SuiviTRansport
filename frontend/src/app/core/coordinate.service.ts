import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface DemoChild {
  id: string; name: string; familyId: string; familyName: string; school: string;
  firstName: string; lastName: string; age: number; schoolClass: string; homeAddress: string;
  parentFirstName: string; parentLastName: string;
}
export interface StudentRegistration {
  parentFirstName: string;
  parentLastName: string;
  numberOfChildren: number;
  children: Array<{ id?: string; firstName: string; lastName: string; age: number; schoolClass: string; homeAddress: string }>;
}
export interface FamilyEstimate {
  tripId: string; tripName: string; type: 'TO_SCHOOL' | 'TO_HOME'; familyId: string; familyName: string; childNames: string[];
  latitude: number; longitude: number; minutesRemaining: number; stopOrder: number;
}
export interface DemoTrip {
  id: string; name: string; type: 'TO_SCHOOL' | 'TO_HOME'; status: 'PLANNED' | 'IN_PROGRESS' | 'COMPLETED'; children: DemoChild[]; latitude: number; longitude: number;
  familyEstimates: FamilyEstimate[];
}
export interface DriverAlert {
  id: string; tripId: string; tripName: string; message: string; delayMinutes: number; createdAt: string;
}

@Injectable({ providedIn: 'root' })
export class CoordinateService {
  constructor(private readonly http: HttpClient) {}

  children(): Observable<DemoChild[]> { return this.http.get<DemoChild[]>('/api/demo/children'); }
  createStudents(registration: StudentRegistration): Observable<DemoChild[]> {
    return this.http.post<DemoChild[]>('/api/demo/students', registration);
  }
  updateFamily(familyId: string, registration: StudentRegistration): Observable<DemoChild[]> {
    return this.http.put<DemoChild[]>(`/api/demo/families/${familyId}/students`, registration);
  }
  trips(): Observable<DemoTrip[]> { return this.http.get<DemoTrip[]>('/api/demo/trips'); }
  createTrip(name: string, type: DemoTrip['type']): Observable<DemoTrip> {
    return this.http.post<DemoTrip>('/api/demo/trips', { name, type });
  }
  deleteTrip(tripId: string): Observable<void> { return this.http.delete<void>(`/api/demo/trips/${tripId}`); }
  trip(tripId: string): Observable<DemoTrip> { return this.http.get<DemoTrip>(`/api/demo/trips/${tripId}`); }
  startTrip(tripId: string): Observable<DemoTrip> { return this.http.post<DemoTrip>(`/api/demo/trips/${tripId}/start`, {}); }
  finishTrip(tripId: string): Observable<DemoTrip> { return this.http.post<DemoTrip>(`/api/demo/trips/${tripId}/finish`, {}); }
  saveTrip(tripId: string, childIds: string[]): Observable<DemoTrip> {
    return this.http.put<DemoTrip>(`/api/demo/trips/${tripId}`, { childIds });
  }
  reorderTrip(tripId: string, childIds: string[]): Observable<DemoTrip> {
    return this.http.put<DemoTrip>(`/api/demo/trips/${tripId}/order`, { childIds });
  }
  updatePosition(tripId: string, latitude: number, longitude: number): Observable<DemoTrip> {
    return this.http.put<DemoTrip>(`/api/demo/trips/${tripId}/position`, { latitude, longitude });
  }
  familyTrip(familyId: string): Observable<FamilyEstimate[]> {
    return this.http.get<FamilyEstimate[]>(`/api/demo/families/${familyId}/trip`);
  }
  familyAlerts(familyId: string): Observable<DriverAlert[]> {
    return this.http.get<DriverAlert[]>(`/api/demo/families/${familyId}/alerts`);
  }
  dismissFamilyAlert(familyId: string, alertId: string): Observable<void> {
    return this.http.delete<void>(`/api/demo/families/${familyId}/alerts/${alertId}`);
  }
  publishAlert(tripId: string, message: string, delayMinutes: number): Observable<DriverAlert> {
    return this.http.post<DriverAlert>(`/api/demo/trips/${tripId}/alerts`, { message, delayMinutes });
  }

  
}
