package fr.transport.suivi.demo.application;

import fr.transport.suivi.demo.api.DemoChild;
import fr.transport.suivi.demo.api.DemoTripRequest;
import fr.transport.suivi.demo.api.DemoTripResponse;
import fr.transport.suivi.demo.api.DemoTripResponse.FamilyEstimate;
import fr.transport.suivi.demo.api.DriverAlertRequest;
import fr.transport.suivi.demo.api.DriverAlertResponse;
import fr.transport.suivi.demo.api.SchoolTripCreateRequest;
import fr.transport.suivi.demo.api.StudentRegistrationRequest;
import fr.transport.suivi.demo.domain.SchoolTrip;
import fr.transport.suivi.demo.domain.SchoolFamily;
import fr.transport.suivi.demo.domain.SchoolStudent;
import fr.transport.suivi.demo.domain.TripType;
import fr.transport.suivi.demo.domain.TripStatus;
import fr.transport.suivi.demo.infrastructure.SchoolTripRepository;
import fr.transport.suivi.demo.infrastructure.SchoolFamilyRepository;
import fr.transport.suivi.demo.infrastructure.SchoolStudentRepository;
import fr.transport.suivi.vehicle.api.VehiclePositionRequest;
import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Comparator;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class DemoTransportService {
    private static final String ROUTE_ONE = "trajet-1";
    private static final String ROUTE_TWO = "trajet-2";
    private static final Map<String, double[]> FAMILY_STOPS = Map.of(
            "family-x", new double[]{48.8602, 2.3470}, "family-y", new double[]{48.8518, 2.3590});

    private final SchoolTripRepository trips;
    private final SchoolFamilyRepository families;
    private final SchoolStudentRepository students;
    private final AtomicReference<VehiclePositionRequest> position =
            new AtomicReference<>(new VehiclePositionRequest(48.8566, 2.3522));
    private final Map<String, List<DriverAlertResponse>> alertsByTrip = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> dismissedAlertsByFamily = new ConcurrentHashMap<>();

    public DemoTransportService(SchoolTripRepository trips, SchoolFamilyRepository families, SchoolStudentRepository students) {
        this.trips = trips;
        this.families = families;
        this.students = students;
    }

    @PostConstruct
    @Transactional
    public void seedDemoTrips() {
        if (students.count() == 0) seedDemoStudents();
        var familyNames = new LinkedHashMap<String, String>();
        families.findAll().forEach(family -> familyNames.put(family.getId(), family.getDisplayName()));
        var studentsWithoutAddress = students.findAll().stream()
                .filter(student -> student.getHomeAddress() == null || student.getHomeAddress().isBlank()
                        || student.getHomeAddress().startsWith("Adresse démo ")).toList();
        studentsWithoutAddress.forEach(student -> student.setHomeAddress("Adresse à renseigner — "
                + familyNames.getOrDefault(student.getFamily().getId(), "famille")));
        if (!studentsWithoutAddress.isEmpty()) students.saveAll(studentsWithoutAddress);
        if (trips.count() == 0) {
            trips.save(new SchoolTrip(ROUTE_ONE, "Trajet 1", TripType.TO_SCHOOL,
                    List.of("child-nadia", "child-youssef")));
            trips.save(new SchoolTrip(ROUTE_TWO, "Trajet 2", TripType.TO_HOME,
                    List.of("child-maxim", "child-julien")));
        }
    }

    private void seedDemoStudents() {
        var familyX = families.save(new SchoolFamily("family-x", "Famille", "X"));
        var familyY = families.save(new SchoolFamily("family-y", "Famille", "Y"));
        students.saveAll(List.of(
                new SchoolStudent("child-nadia", familyX, "Nadia", "X", 8, "CE2", "Adresse démo Famille X"),
                new SchoolStudent("child-maxim", familyX, "Maxim", "X", 9, "CM1", "Adresse démo Famille X"),
                new SchoolStudent("child-youssef", familyY, "Youssef", "Y", 8, "CE2", "Adresse démo Famille Y"),
                new SchoolStudent("child-julien", familyY, "Julien", "Y", 10, "CM2", "Adresse démo Famille Y")));
    }

    @Transactional(readOnly = true)
    public List<DemoChild> availableChildren() {
        return students.findAll().stream().map(this::toDemoChild)
                .sorted(Comparator.comparing(DemoChild::familyName).thenComparing(DemoChild::firstName)).toList();
    }

    @Transactional
    public List<DemoChild> createStudents(StudentRegistrationRequest request) {
        if (!request.numberOfChildren().equals(request.children().size())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le nombre d’enfants doit correspondre aux fiches renseignées");
        }
        var family = families.save(new SchoolFamily(UUID.randomUUID().toString(),
                request.parentFirstName().trim(), request.parentLastName().trim()));
        var saved = request.children().stream().map(child -> new SchoolStudent(
                UUID.randomUUID().toString(), family, child.firstName().trim(), child.lastName().trim(),
                child.age(), child.schoolClass().trim(), child.homeAddress().trim())).toList();
        return students.saveAll(saved).stream().map(this::toDemoChild).toList();
    }

    @Transactional
    public List<DemoChild> updateFamily(String familyId, StudentRegistrationRequest request) {
        if (!request.numberOfChildren().equals(request.children().size())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le nombre d’enfants doit correspondre aux fiches renseignées");
        }
        var family = families.findById(familyId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Famille introuvable"));
        family.setParentNames(request.parentFirstName().trim(), request.parentLastName().trim());

        var existingById = new LinkedHashMap<String, SchoolStudent>();
        students.findAll().stream().filter(student -> student.getFamily().getId().equals(familyId))
                .forEach(student -> existingById.put(student.getId(), student));
        var updatedStudents = new ArrayList<SchoolStudent>();
        for (var child : request.children()) {
            var student = child.id() == null || child.id().isBlank() ? null : existingById.remove(child.id());
            if (student == null && child.id() != null && !child.id().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Un élève sélectionné ne correspond pas à cette famille");
            }
            if (student == null) {
                student = new SchoolStudent(UUID.randomUUID().toString(), family, child.firstName().trim(),
                        child.lastName().trim(), child.age(), child.schoolClass().trim(), child.homeAddress().trim());
            } else {
                student.updateDetails(child.firstName().trim(), child.lastName().trim(), child.age(),
                        child.schoolClass().trim(), child.homeAddress().trim());
            }
            updatedStudents.add(student);
        }

        if (!existingById.isEmpty()) {
            var removedIds = existingById.keySet();
            trips.findAll().forEach(trip -> trip.setChildIds(
                    trip.getChildIds().stream().filter(id -> !removedIds.contains(id)).toList()));
            students.deleteAll(existingById.values());
        }
        return students.saveAll(updatedStudents).stream().map(this::toDemoChild).toList();
    }

    @Transactional(readOnly = true)
    public List<DemoTripResponse> allTrips() {
        return trips.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public DemoTripResponse createTrip(SchoolTripCreateRequest request) {
        var name = request.name().trim();
        var trip = trips.save(new SchoolTrip(UUID.randomUUID().toString(), name, request.type(), List.of()));
        return toResponse(trip);
    }

    @Transactional
    public void deleteTrip(String tripId) {
        if (!trips.existsById(tripId)) throw new ResponseStatusException(NOT_FOUND, "Trajet introuvable");
        trips.deleteById(tripId);
        alertsByTrip.remove(tripId);
    }

    @Transactional
    public DemoTripResponse saveTrip(String tripId, DemoTripRequest request) {
        var trip = findTrip(tripId);
        var byId = new LinkedHashMap<String, DemoChild>();
        availableChildren().forEach(child -> byId.put(child.id(), child));
        var selected = new ArrayList<DemoChild>();
        for (var childId : request.childIds()) {
            var child = byId.get(childId);
            if (child == null) throw new ResponseStatusException(NOT_FOUND, "Un enfant sélectionné est introuvable");
            if (selected.stream().anyMatch(item -> item.id().equals(childId))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Un enfant ne peut apparaître qu’une fois par trajet");
            }
            selected.add(child);
        }
        trip.setChildIds(selected.stream().map(DemoChild::id).toList());
        return toResponse(trip);
    }

    @Transactional
    public DemoTripResponse reorderTrip(String tripId, DemoTripRequest request) {
        var trip = findTrip(tripId);
        var existing = trip.getChildIds();
        if (request.childIds().size() != existing.size()
                || !request.childIds().stream().allMatch(existing::contains)
                || request.childIds().stream().distinct().count() != existing.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le nouvel ordre doit contenir exactement les enfants déjà affectés au trajet");
        }
        trip.setChildIds(request.childIds());
        return toResponse(trip);
    }

    @Transactional(readOnly = true)
    public DemoTripResponse currentTrip(String tripId) { return toResponse(findTrip(tripId)); }

    @Transactional
    public DemoTripResponse startTrip(String tripId) {
        var trip = findTrip(tripId);
        if (trip.getChildIds().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ajoutez des enfants avant de démarrer le trajet");
        }
        if (trips.existsByStatusAndIdNot(TripStatus.IN_PROGRESS, tripId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un autre trajet est déjà en cours. Terminez-le avant d’en démarrer un nouveau");
        }
        trip.setStatus(TripStatus.IN_PROGRESS);
        return toResponse(trip);
    }

    @Transactional
    public DemoTripResponse finishTrip(String tripId) {
        var trip = findTrip(tripId);
        if (trip.getStatus() != TripStatus.IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ce trajet n’est pas en cours");
        }
        trip.setStatus(TripStatus.COMPLETED);
        return toResponse(trip);
    }

    @Transactional(readOnly = true)
    public List<FamilyEstimate> familyTrips(String familyId) {
        var results = trips.findAll().stream().filter(trip -> trip.getStatus() == TripStatus.IN_PROGRESS)
                .map(this::toResponse)
                .flatMap(trip -> trip.familyEstimates().stream())
                .filter(estimate -> estimate.familyId().equals(familyId)).toList();
        if (results.isEmpty()) throw new ResponseStatusException(NOT_FOUND, "Aucun trajet actif pour cette famille");
        return results;
    }

    public VehiclePositionRequest updatePosition(VehiclePositionRequest updated) {
        position.set(updated);
        return updated;
    }

    @Transactional
    public DemoTripResponse updateTripPosition(String tripId, VehiclePositionRequest updated) {
        var trip = findTrip(tripId);
        if (trip.getStatus() != TripStatus.IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La position ne peut être envoyée que pendant un trajet en cours");
        }
        position.set(updated);
        return toResponse(trip);
    }

    @Transactional
    public DriverAlertResponse publishAlert(String tripId, DriverAlertRequest request) {
        var trip = findTrip(tripId);
        if (trip.getStatus() != TripStatus.IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Démarrez le trajet avant d’envoyer un message aux familles");
        }
        if (trip.getChildIds().isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Aucun enfant n’est affecté à ce trajet");
        var alert = new DriverAlertResponse(UUID.randomUUID().toString(), tripId, trip.getName(),
                request.message().trim(), request.delayMinutes(), Instant.now());
        alertsByTrip.compute(tripId, (key, existing) -> {
            var updated = new ArrayList<DriverAlertResponse>();
            updated.add(alert);
            if (existing != null) updated.addAll(existing.stream().limit(9).toList());
            return List.copyOf(updated);
        });
        return alert;
    }

    @Transactional(readOnly = true)
    public List<DriverAlertResponse> familyAlerts(String familyId) {
        var familyTripIds = trips.findAll().stream()
                .filter(trip -> trip.getStatus() == TripStatus.IN_PROGRESS)
                .filter(trip -> trip.getChildIds().stream().map(this::findChild)
                        .anyMatch(child -> child.familyId().equals(familyId)))
                .map(SchoolTrip::getId).toList();
        if (familyTripIds.isEmpty()) throw new ResponseStatusException(NOT_FOUND, "Aucun trajet actif pour cette famille");
        return familyTripIds.stream().flatMap(id -> alertsByTrip.getOrDefault(id, List.of()).stream())
                .filter(alert -> !dismissedAlertsByFamily.getOrDefault(familyId, Set.of()).contains(alert.id()))
                .sorted((a, b) -> b.createdAt().compareTo(a.createdAt())).toList();
    }

    @Transactional(readOnly = true)
    public void dismissFamilyAlert(String familyId, String alertId) {
        var familyHasAlert = trips.findAll().stream()
                .filter(trip -> trip.getStatus() == TripStatus.IN_PROGRESS)
                .filter(trip -> trip.getChildIds().stream().map(this::findChild)
                        .anyMatch(child -> child.familyId().equals(familyId)))
                .map(SchoolTrip::getId)
                .anyMatch(tripId -> alertsByTrip.getOrDefault(tripId, List.of()).stream()
                        .anyMatch(alert -> alert.id().equals(alertId)));
        if (!familyHasAlert) throw new ResponseStatusException(NOT_FOUND, "Notification introuvable pour cette famille");
        dismissedAlertsByFamily.computeIfAbsent(familyId, ignored -> ConcurrentHashMap.newKeySet()).add(alertId);
    }

    private DemoTripResponse toResponse(SchoolTrip trip) {
        var children = trip.getChildIds().stream().map(this::findChild).toList();
        return new DemoTripResponse(trip.getId(), trip.getName(), trip.getType().name(), trip.getStatus().name(), children,
                position.get().latitude(), position.get().longitude(), estimates(trip, children));
    }

    private List<FamilyEstimate> estimates(SchoolTrip trip, List<DemoChild> children) {
        var estimates = new ArrayList<FamilyEstimate>();
        var orderedStops = children.stream().map(DemoChild::familyId).distinct().toList();
        var vehiclePosition = position.get();
        var previousLatitude = vehiclePosition.latitude();
        var previousLongitude = vehiclePosition.longitude();
        var cumulativeDistanceKm = 0.0;
        for (var familyId : orderedStops) {
            var stop = familyStop(familyId);
            var names = children.stream().filter(child -> child.familyId().equals(familyId)).map(DemoChild::name).toList();
            cumulativeDistanceKm += haversineKm(previousLatitude, previousLongitude, stop[0], stop[1]);
            previousLatitude = stop[0];
            previousLongitude = stop[1];
            // Arrival time follows the actual ordered route: each stop includes all preceding route segments.
            var minutes = Math.max(1, (int) Math.ceil(cumulativeDistanceKm / 25.0 * 60.0));
            var stopOrder = (int) children.stream().takeWhile(child -> !child.familyId().equals(familyId))
                    .map(DemoChild::familyId).distinct().count() + 1;
            var familyName = children.stream().filter(child -> child.familyId().equals(familyId))
                    .map(DemoChild::familyName).findFirst().orElse(familyId);
            estimates.add(new FamilyEstimate(trip.getId(), trip.getName(), trip.getType().name(), familyId, familyName,
                    names, stop[0], stop[1], minutes, stopOrder));
        }
        return estimates;
    }

    private SchoolTrip findTrip(String tripId) {
        return trips.findById(tripId).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Trajet introuvable"));
    }

    private DemoChild findChild(String childId) {
        return students.findById(childId).map(this::toDemoChild)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Enfant introuvable"));
    }

    private DemoChild toDemoChild(SchoolStudent student) {
        var family = student.getFamily();
        return new DemoChild(student.getId(), student.getFirstName() + " " + student.getLastName(), family.getId(),
                family.getDisplayName(), "École des Tilleuls", student.getFirstName(), student.getLastName(),
                student.getAge(), student.getSchoolClass(), student.getHomeAddress(),
                family.getParentFirstName(), family.getParentLastName());
    }

    private double[] familyStop(String familyId) {
        var knownStop = FAMILY_STOPS.get(familyId);
        if (knownStop != null) return knownStop;
        // Demo coordinates for newly registered families until their real address is configured.
        var offset = Math.floorMod(familyId.hashCode(), 17) - 8;
        return new double[]{48.8651 + offset * 0.0012, 2.3416 + offset * 0.0011};
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        var earthRadiusKm = 6371.0;
        var dLat = Math.toRadians(lat2 - lat1);
        var dLon = Math.toRadians(lon2 - lon1);
        var a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.pow(Math.sin(dLon / 2), 2);
        return earthRadiusKm * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
