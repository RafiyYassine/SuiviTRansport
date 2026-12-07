import { AfterViewInit, Component, ElementRef, OnDestroy, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import * as L from 'leaflet';
import { CoordinateService, DemoChild, DemoTrip, DriverAlert, FamilyEstimate, StudentRegistration } from './core/coordinate.service';

type Screen = 'home' | 'driver' | 'director' | 'family';
interface StudentFormChild { id?: string; firstName: string; lastName: string; age: number | null; schoolClass: string; homeAddress: string; }
interface FamilyOption { id: string; name: string; initials: string; color: string; }

@Component({
  selector: 'app-root', standalone: true, imports: [CommonModule, FormsModule],
  templateUrl: './app.component.html',
})
export class AppComponent implements AfterViewInit, OnDestroy {
  @ViewChild('mapElement') private mapElement?: ElementRef<HTMLDivElement>;
  private map?: L.Map;
  private vehicleMarker?: L.Marker;
  private routeLine?: L.Polyline;
  private readonly familyStops: Record<string, L.LatLng> = {
    'family-x': L.latLng(48.8602, 2.3470), 'family-y': L.latLng(48.8518, 2.3590),
  };
  private readonly school = L.latLng(48.8651, 2.3416);
  private refreshTimer?: ReturnType<typeof setInterval>;
  private routeRefreshTimer?: ReturnType<typeof setInterval>;
  private gpsWatchId?: number;
  private lastGpsSentAt = 0;
  gpsTracking = false;
  screen: Screen = 'home';
  children: DemoChild[] = [];
  selectedChildIds: string[] = [];
  trips: DemoTrip[] = [];
  newTripName = '';
  newTripType: DemoTrip['type'] = 'TO_SCHOOL';
  tripId = 'trajet-1';
  trip?: DemoTrip;
  family?: FamilyEstimate;
  familyTrips: FamilyEstimate[] = [];
  familyAlerts: DriverAlert[] = [];
  familyId = '';
  latitude = 48.8566;
  longitude = 2.3522;
  errorMessage = '';
  busy = false;
  alertMessage = '';
  delayMinutes = 15;
  sendingAlert = false;
  alertSent = false;
  draggedIndex = -1;
  showStudentForm = false;
  studentSuccessMessage = '';
  parentFirstName = '';
  parentLastName = '';
  numberOfChildren = 1;
  studentFormChildren: StudentFormChild[] = [this.emptyStudentFormChild()];
  editingFamilyId: string | null = null;

  get familyOptions(): FamilyOption[] {
    const grouped = new Map<string, DemoChild>();
    this.children.forEach((child) => { if (!grouped.has(child.familyId)) grouped.set(child.familyId, child); });
    if (!grouped.size) return [
      { id: 'family-x', name: 'Famille X', initials: 'X', color: 'purple' },
      { id: 'family-y', name: 'Famille Y', initials: 'Y', color: 'orange' },
    ];
    return [...grouped.values()].map((child, index) => ({
      id: child.familyId,
      name: child.familyName,
      initials: child.familyId === 'family-x' ? 'X' : child.familyId === 'family-y' ? 'Y'
        : child.familyName.split(/\s+/).slice(0, 2).map((part) => part.charAt(0)).join('').toUpperCase(),
      color: child.familyId === 'family-y' || index % 2 === 1 ? 'orange' : 'purple',
    }));
  }

  hasRegisteredFamily(familyId: string): boolean {
    return this.children.some((child) => child.familyId === familyId);
  }

  constructor(private readonly api: CoordinateService) {}

  ngAfterViewInit(): void { this.loadChildren(); }
  ngOnDestroy(): void { this.clearView(); }

  loadChildren(): void {
    this.api.children().subscribe({ next: (children) => this.children = children,
      error: () => this.errorMessage = 'Impossible de joindre le serveur.' });
  }

  openStudentForm(): void {
    this.editingFamilyId = null;
    this.studentSuccessMessage = '';
    this.errorMessage = '';
    this.parentFirstName = '';
    this.parentLastName = '';
    this.numberOfChildren = 1;
    this.studentFormChildren = [this.emptyStudentFormChild()];
    this.showStudentForm = true;
  }

  editFamily(family: FamilyOption): void {
    const familyChildren = this.children.filter((child) => child.familyId === family.id);
    if (!familyChildren.length) return;
    this.editingFamilyId = family.id;
    this.studentSuccessMessage = '';
    this.errorMessage = '';
    this.parentFirstName = familyChildren[0].parentFirstName;
    this.parentLastName = familyChildren[0].parentLastName;
    this.numberOfChildren = familyChildren.length;
    this.studentFormChildren = familyChildren.map((child) => ({
      id: child.id, firstName: child.firstName, lastName: child.lastName,
      age: child.age, schoolClass: child.schoolClass, homeAddress: child.homeAddress,
    }));
    this.showStudentForm = true;
  }

  cancelStudentForm(): void { this.showStudentForm = false; }

  resizeStudentForm(count: number): void {
    const safeCount = Math.max(1, Math.min(10, Math.floor(Number(count) || 1)));
    this.numberOfChildren = safeCount;
    while (this.studentFormChildren.length < safeCount) this.studentFormChildren.push(this.emptyStudentFormChild());
    this.studentFormChildren = this.studentFormChildren.slice(0, safeCount);
  }

  saveStudents(): void {
    const children = this.studentFormChildren;
    if (!this.parentFirstName.trim() || !this.parentLastName.trim()
      || children.some((child) => !child.firstName.trim() || !child.lastName.trim()
        || !child.schoolClass.trim() || !child.homeAddress.trim()
        || child.age === null || child.age < 1 || child.age > 18)) {
      this.errorMessage = 'Complétez le nom du parent et toutes les informations des enfants, y compris leur adresse.';
      return;
    }
    const request: StudentRegistration = {
      parentFirstName: this.parentFirstName.trim(),
      parentLastName: this.parentLastName.trim(),
      numberOfChildren: this.numberOfChildren,
      children: children.map((child) => ({
        ...(child.id ? { id: child.id } : {}),
        firstName: child.firstName.trim(), lastName: child.lastName.trim(),
        age: child.age!, schoolClass: child.schoolClass.trim(), homeAddress: child.homeAddress.trim(),
      })),
    };
    this.busy = true;
    this.errorMessage = '';
    const familyId = this.editingFamilyId;
    const saveRequest = familyId ? this.api.updateFamily(familyId, request) : this.api.createStudents(request);
    saveRequest.subscribe({
      next: (savedChildren) => {
        if (familyId) {
          this.children = [...this.children.filter((child) => child.familyId !== familyId), ...savedChildren];
        } else {
          this.children = [...this.children, ...savedChildren];
        }
        this.busy = false;
        this.showStudentForm = false;
        this.editingFamilyId = null;
        const familyName = savedChildren[0]?.familyName;
        this.studentSuccessMessage = familyId
          ? `Les informations de ${familyName} ont été mises à jour.`
          : `${savedChildren.length} ${savedChildren.length === 1 ? 'élève ajouté' : 'élèves ajoutés'} pour ${familyName}.`;
        if (familyId && this.trip) this.selectTrip(this.trip.id);
      },
      error: (error) => {
        this.busy = false;
        this.errorMessage = error?.error?.detail ?? 'L’enregistrement des élèves a échoué.';
      },
    });
  }

  private emptyStudentFormChild(): StudentFormChild {
    return { firstName: '', lastName: '', age: null, schoolClass: '', homeAddress: '' };
  }

  openDriver(): void {
    this.openOrganizer('driver');
  }

  openDirector(): void { this.openOrganizer('director'); }

  private openOrganizer(role: 'driver' | 'director'): void {
    this.clearView(); this.screen = role; this.errorMessage = '';
    this.routeRefreshTimer = setInterval(() => this.refreshTripStatuses(), 2500);
    this.api.trips().subscribe({
      next: (trips) => {
        this.trips = trips;
        if (trips.length) this.selectTrip(trips.some((trip) => trip.id === this.tripId) ? this.tripId : trips[0].id);
        else { this.trip = undefined; this.selectedChildIds = []; }
      },
      error: () => this.errorMessage = 'Impossible de charger les trajets.',
    });
  }

  selectTrip(tripId: string): void {
    this.tripId = tripId;
    this.api.trip(tripId).subscribe({ next: (trip) => {
      this.trip = trip; this.selectedChildIds = trip.children.map((child) => child.id);
      this.latitude = trip.latitude; this.longitude = trip.longitude;
      this.moveMarker(); this.refreshRouteLine();
      if ((this.screen === 'driver' || this.screen === 'director') && !this.map) setTimeout(() => this.initializeMap(true), 0);
    }, error: () => this.errorMessage = 'Impossible de charger ce trajet.' });
  }

  createTrip(): void {
    this.errorMessage = '';
    this.busy = true;
    this.api.saveTrip(this.tripId, this.selectedChildIds).subscribe({
      next: (trip) => {
        this.trip = trip; this.updateTripInList(trip); this.latitude = trip.latitude; this.longitude = trip.longitude;
        this.refreshRouteLine();
        this.busy = false; setTimeout(() => this.initializeMap(true), 0);
      }, error: (error) => {
        this.busy = false; this.errorMessage = error?.error?.detail ?? 'La création du trajet a échoué.';
      },
    });
  }

  createRoute(): void {
    const name = this.newTripName.trim();
    if (!name) { this.errorMessage = 'Saisissez un nom pour le trajet.'; return; }
    this.busy = true; this.errorMessage = '';
    this.api.createTrip(name, this.newTripType).subscribe({
      next: (trip) => {
        this.trips = [...this.trips, trip]; this.newTripName = ''; this.busy = false;
        this.selectTrip(trip.id);
      },
      error: (error) => { this.busy = false; this.errorMessage = error?.error?.detail ?? 'La création du trajet a échoué.'; },
    });
  }

  deleteRoute(): void {
    if (!this.trip || this.screen !== 'director') return;
    const deletedId = this.trip.id;
    this.busy = true; this.errorMessage = '';
    this.api.deleteTrip(deletedId).subscribe({
      next: () => {
        this.trips = this.trips.filter((trip) => trip.id !== deletedId); this.busy = false;
        if (this.trips.length) this.selectTrip(this.trips[0].id);
        else { this.trip = undefined; this.tripId = ''; this.selectedChildIds = []; this.map?.remove(); this.map = undefined; this.vehicleMarker = undefined; this.routeLine = undefined; }
      },
      error: (error) => { this.busy = false; this.errorMessage = error?.error?.detail ?? 'La suppression du trajet a échoué.'; },
    });
  }

  private updateTripInList(trip: DemoTrip): void {
    this.trips = this.trips.map((current) => current.id === trip.id ? trip : current);
  }

  tripTypeLabel(type: DemoTrip['type'] | undefined): string {
    return type === 'TO_HOME' ? 'Retour vers les maisons' : 'Ramassage vers l’école';
  }

  tripStatusLabel(status: DemoTrip['status'] | undefined): string {
    if (status === 'IN_PROGRESS') return 'En cours';
    if (status === 'COMPLETED') return 'Terminé';
    return 'À démarrer';
  }

  get hasOtherActiveTrip(): boolean {
    return this.trips.some((route) => route.status === 'IN_PROGRESS' && route.id !== this.trip?.id);
  }

  private refreshTripStatuses(): void {
    if (this.screen !== 'driver' && this.screen !== 'director') return;
    this.api.trips().subscribe({ next: (trips) => {
      this.trips = trips;
      const selected = trips.find((route) => route.id === this.trip?.id);
      if (selected && this.trip) this.trip = { ...this.trip, status: selected.status };
    } });
  }

  startSelectedTrip(): void { this.updateTripStatus('start'); }
  finishSelectedTrip(): void { this.updateTripStatus('finish'); }

  private updateTripStatus(action: 'start' | 'finish'): void {
    if (!this.trip || this.screen !== 'driver') return;
    if (action === 'start') {
      if (!navigator.geolocation) {
        this.errorMessage = 'La géolocalisation n’est pas disponible sur cet appareil.';
        return;
      }
      this.busy = true; this.errorMessage = '';
      navigator.geolocation.getCurrentPosition(
        (position) => this.startTripWithPosition(position),
        (error) => {
          this.busy = false;
          this.errorMessage = error.code === error.PERMISSION_DENIED
            ? 'Autorisez la localisation pour démarrer le suivi du trajet.'
            : 'Position GPS indisponible. Vérifiez que la localisation du téléphone est activée.';
        },
        { enableHighAccuracy: true, timeout: 15000, maximumAge: 0 },
      );
      return;
    }
    this.busy = true; this.errorMessage = '';
    this.api.finishTrip(this.trip.id).subscribe({
      next: (trip) => {
        this.stopGpsTracking(); this.trip = trip; this.updateTripInList(trip);
        this.busy = false; this.tripId = trip.id;
        this.vehicleMarker?.dragging?.enable();
      },
      error: (error) => { this.busy = false; this.errorMessage = error?.error?.detail ?? 'Le statut du trajet n’a pas pu être modifié.'; },
    });
  }

  resumeGpsTracking(): void {
    if (!this.trip || this.trip.status !== 'IN_PROGRESS' || !navigator.geolocation) return;
    this.busy = true; this.errorMessage = '';
    navigator.geolocation.getCurrentPosition(
      (position) => { this.busy = false; this.activateGpsTracking(position); },
      () => { this.busy = false; this.errorMessage = 'Autorisez la localisation et vérifiez que le GPS du téléphone est activé.'; },
      { enableHighAccuracy: true, timeout: 15000, maximumAge: 0 },
    );
  }

  useMapSimulation(): void {
    this.stopGpsTracking();
    this.vehicleMarker?.dragging?.enable();
  }

  private startTripWithPosition(position: GeolocationPosition): void {
    const tripId = this.trip!.id;
    this.api.startTrip(tripId).subscribe({
      next: (trip) => {
        this.trip = trip; this.updateTripInList(trip); this.tripId = trip.id;
        this.busy = false; this.activateGpsTracking(position);
      },
      error: (error) => {
        this.busy = false;
        this.errorMessage = error?.error?.detail ?? 'Le trajet n’a pas pu démarrer.';
      },
    });
  }

  private activateGpsTracking(position: GeolocationPosition): void {
    if (!navigator.geolocation || !this.trip) return;
    this.gpsTracking = true; this.lastGpsSentAt = 0;
    this.vehicleMarker?.dragging?.enable();
    this.sendGpsPosition(position);
    this.gpsWatchId = navigator.geolocation.watchPosition(
      (nextPosition) => {
        if (Date.now() - this.lastGpsSentAt >= 30000) this.sendGpsPosition(nextPosition);
      },
      () => this.errorMessage = 'Le signal GPS est momentanément indisponible. Le suivi reprendra automatiquement dès réception d’une nouvelle position.',
      { enableHighAccuracy: true, maximumAge: 10000, timeout: 20000 },
    );
  }

  private sendGpsPosition(position: GeolocationPosition): void {
    if (!this.trip || this.trip.status !== 'IN_PROGRESS') return;
    const latitude = Number(position.coords.latitude.toFixed(6));
    const longitude = Number(position.coords.longitude.toFixed(6));
    this.lastGpsSentAt = Date.now();
    this.api.updatePosition(this.trip.id, latitude, longitude).subscribe({
      next: (trip) => {
        this.trip = trip; this.updateTripInList(trip);
        this.latitude = trip.latitude; this.longitude = trip.longitude; this.moveMarker();
        this.errorMessage = '';
      },
      error: () => this.errorMessage = 'La position GPS n’a pas pu être envoyée. Vérifiez la connexion internet.',
    });
  }

  private stopGpsTracking(): void {
    if (this.gpsWatchId !== undefined && navigator.geolocation) navigator.geolocation.clearWatch(this.gpsWatchId);
    this.gpsWatchId = undefined; this.gpsTracking = false;
  }

  toggleChild(id: string): void {
    if (this.screen !== 'director') return;
    this.selectedChildIds = this.selectedChildIds.includes(id)
      ? this.selectedChildIds.filter((selected) => selected !== id)
      : [...this.selectedChildIds, id];
  }

  isSelected(id: string): boolean { return this.selectedChildIds.includes(id); }
  childById(id: string): DemoChild | undefined { return this.children.find((child) => child.id === id); }
  minutesFor(familyId: string): number | undefined {
    return this.trip?.familyEstimates.find((estimate) => estimate.familyId === familyId)?.minutesRemaining;
  }
  stopOrderFor(familyId: string): number | undefined {
    return this.trip?.familyEstimates.find((estimate) => estimate.familyId === familyId)?.stopOrder;
  }
  get hasApproachAlert(): boolean { return this.familyTrips.some((trip) => trip.minutesRemaining <= 4); }

  dragStart(event: DragEvent, index: number): void {
    this.draggedIndex = index;
    if (event.dataTransfer) event.dataTransfer.effectAllowed = 'move';
  }
  allowDrop(event: DragEvent): void { event.preventDefault(); }
  dropAt(event: DragEvent, targetIndex: number): void {
    event.preventDefault();
    if (this.draggedIndex < 0 || this.draggedIndex === targetIndex) return;
    const order = [...this.selectedChildIds];
    const [moved] = order.splice(this.draggedIndex, 1);
    order.splice(targetIndex, 0, moved);
    this.draggedIndex = -1; this.selectedChildIds = order;
    if (this.trip && order.length === this.trip.children.length
        && order.every((id) => this.trip!.children.some((child) => child.id === id))) {
      this.api.reorderTrip(this.tripId, order).subscribe({
        next: (trip) => { this.trip = trip; this.updateTripInList(trip); this.refreshRouteLine(); },
        error: () => this.errorMessage = 'Le nouvel ordre n’a pas pu être enregistré.',
      });
    }
  }

  sendDriverAlert(): void {
    const message = this.alertMessage.trim();
    if (!message || this.delayMinutes < 1 || this.delayMinutes > 180) return;
    this.sendingAlert = true; this.alertSent = false; this.errorMessage = '';
    this.api.publishAlert(this.tripId, message, this.delayMinutes).subscribe({
      next: () => { this.sendingAlert = false; this.alertSent = true; this.alertMessage = ''; },
      error: () => { this.sendingAlert = false; this.errorMessage = 'Le message n’a pas pu être envoyé aux familles.'; },
    });
  }

  dismissAlert(alert: DriverAlert): void {
    this.api.dismissFamilyAlert(this.familyId, alert.id).subscribe({
      next: () => this.familyAlerts = this.familyAlerts.filter((item) => item.id !== alert.id),
      error: () => this.errorMessage = 'La notification n’a pas pu être retirée.',
    });
  }

  loginFamily(id: string): void {
    this.clearView(); this.screen = 'family'; this.familyId = id; this.family = undefined;
    this.familyTrips = []; this.familyAlerts = [];
    this.errorMessage = '';
    this.refreshFamily(); this.startRefresh();
  }

  goHome(): void { this.clearView(); this.screen = 'home'; this.errorMessage = ''; }

  private refreshFamily(): void {
    this.api.familyTrip(this.familyId).subscribe({
      next: (family) => {
        this.familyTrips = family;
        this.family = family[0];
        this.api.familyAlerts(this.familyId).subscribe({ next: (alerts) => this.familyAlerts = alerts });
        this.api.trip(family[0].tripId).subscribe({ next: (trip) => {
          this.tripId = trip.id; this.trip = trip; this.latitude = trip.latitude; this.longitude = trip.longitude;
          this.moveMarker();
          this.refreshRouteLine();
          if (!this.map) setTimeout(() => this.initializeMap(false), 0);
        } });
      }, error: (error) => {
        if (error?.status === 404) {
          this.family = undefined; this.familyTrips = []; this.familyAlerts = []; this.trip = undefined;
          this.map?.remove(); this.map = undefined; this.vehicleMarker = undefined; this.routeLine = undefined;
          this.errorMessage = 'Aucun trajet en cours pour vos enfants. Le suivi apparaîtra ici dès que le chauffeur démarrera un trajet.';
        } else this.errorMessage = 'Impossible de charger le suivi.';
      },
    });
  }

  private startRefresh(): void {
    this.refreshTimer = setInterval(() => this.refreshFamily(), 2500);
  }
  private stopRefresh(): void { if (this.refreshTimer) clearInterval(this.refreshTimer); this.refreshTimer = undefined; }
  private clearView(): void {
    this.stopGpsTracking();
    this.stopRefresh();
    if (this.routeRefreshTimer) clearInterval(this.routeRefreshTimer);
    this.routeRefreshTimer = undefined;
    this.map?.remove(); this.map = undefined; this.vehicleMarker = undefined; this.routeLine = undefined;
  }

  private initializeMap(draggable: boolean): void {
    if (!this.mapElement || this.map) return;
    this.map = L.map(this.mapElement.nativeElement, { zoomControl: false }).setView([this.latitude, this.longitude], 14);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap contributors', maxZoom: 19,
    }).addTo(this.map);
    L.control.zoom({ position: 'bottomright' }).addTo(this.map);
    this.routeLine = L.polyline(this.routePath(), {
      color: '#8279df', weight: 3, opacity: 0.7, dashArray: '6 7',
    }).addTo(this.map);
    L.circleMarker(this.school, {
      radius: 9, color: '#4b9b77', weight: 3, fillColor: '#fff', fillOpacity: 1,
    }).addTo(this.map).bindTooltip('École des Tilleuls', { permanent: true, direction: 'top', offset: [0, -7], className: 'map-stop-label school-label' });
    this.familyOptions.forEach((family, index) => L.circleMarker(this.stopForFamily(family.id), {
      radius: 8, color: index === 0 ? '#6c61e9' : '#ed9658', weight: 3, fillColor: '#fff', fillOpacity: 1,
    }).addTo(this.map!).bindTooltip(family.name, {
      permanent: true, direction: 'top', offset: [0, -7], className: index === 0 ? 'map-stop-label dupont-label' : 'map-stop-label martin-label',
    }));
    this.vehicleMarker = L.marker([this.latitude, this.longitude], { draggable: draggable && !this.gpsTracking })
      .addTo(this.map).bindTooltip(draggable ? 'Déplacez le véhicule' : 'Position du véhicule');
    if (draggable) this.vehicleMarker.on('dragend', () => {
      const point = this.vehicleMarker?.getLatLng(); if (!point) return;
      this.latitude = Number(point.lat.toFixed(5)); this.longitude = Number(point.lng.toFixed(5));
      this.api.updatePosition(this.tripId, this.latitude, this.longitude).subscribe({
        next: (trip) => this.trip = trip,
        error: () => this.errorMessage = 'La position n’a pas pu être enregistrée.',
      });
    });
    setTimeout(() => this.map?.invalidateSize(), 0);
  }

  private moveMarker(): void {
    if (this.vehicleMarker) this.vehicleMarker.setLatLng([this.latitude, this.longitude]);
  }

  private routePath(): L.LatLng[] {
    const orderedStops = [...new Set((this.trip?.children ?? []).map((child) => child.familyId))]
      .map((familyId) => this.stopForFamily(familyId));
    return this.trip?.type === 'TO_SCHOOL'
      ? [...orderedStops, this.school]
      : [this.school, ...orderedStops];
  }

  private refreshRouteLine(): void {
    this.routeLine?.setLatLngs(this.routePath());
  }

  private stopForFamily(familyId: string): L.LatLng {
    const knownStop = this.familyStops[familyId];
    if (knownStop) return knownStop;
    let hash = 0;
    for (const character of familyId) hash = (hash * 31 + character.charCodeAt(0)) | 0;
    const offset = ((hash % 17) + 17) % 17 - 8;
    return L.latLng(this.school.lat + offset * 0.0012, this.school.lng + offset * 0.0011);
  }
}
