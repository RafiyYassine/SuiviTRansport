package fr.transport.suivi.demo.api;

import fr.transport.suivi.demo.application.DemoTransportService;
import fr.transport.suivi.demo.api.SchoolTripCreateRequest;
import fr.transport.suivi.demo.api.StudentRegistrationRequest;
import fr.transport.suivi.vehicle.api.VehiclePositionRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/demo")
public class DemoTransportController {
    private final DemoTransportService service;

    public DemoTransportController(DemoTransportService service) { this.service = service; }

    @GetMapping("/children")
    public List<DemoChild> children() { return service.availableChildren(); }

    @PostMapping("/students")
    public List<DemoChild> createStudents(@Valid @RequestBody StudentRegistrationRequest request) {
        return service.createStudents(request);
    }

    @PutMapping("/families/{familyId}/students")
    public List<DemoChild> updateFamily(@PathVariable String familyId,
                                        @Valid @RequestBody StudentRegistrationRequest request) {
        return service.updateFamily(familyId, request);
    }

    @GetMapping("/trips")
    public List<DemoTripResponse> trips() { return service.allTrips(); }

    @PostMapping("/trips")
    public DemoTripResponse createTrip(@Valid @RequestBody SchoolTripCreateRequest request) {
        return service.createTrip(request);
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/trips/{tripId}")
    public void deleteTrip(@PathVariable String tripId) { service.deleteTrip(tripId); }

    @GetMapping("/trips/{tripId}")
    public DemoTripResponse currentTrip(@PathVariable String tripId) { return service.currentTrip(tripId); }

    @PostMapping("/trips/{tripId}/start")
    public DemoTripResponse startTrip(@PathVariable String tripId) { return service.startTrip(tripId); }

    @PostMapping("/trips/{tripId}/finish")
    public DemoTripResponse finishTrip(@PathVariable String tripId) { return service.finishTrip(tripId); }

    @PutMapping("/trips/{tripId}")
    public DemoTripResponse saveTrip(@PathVariable String tripId, @Valid @RequestBody DemoTripRequest request) {
        return service.saveTrip(tripId, request);
    }

    @PutMapping("/trips/{tripId}/order")
    public DemoTripResponse reorderTrip(@PathVariable String tripId, @Valid @RequestBody DemoTripRequest request) {
        return service.reorderTrip(tripId, request);
    }

    @PutMapping("/position")
    public DemoTripResponse updatePosition(@Valid @RequestBody VehiclePositionRequest position) {
        service.updatePosition(position);
        return service.currentTrip("trajet-1");
    }

    @PutMapping("/trips/{tripId}/position")
    public DemoTripResponse updateTripPosition(@PathVariable String tripId,
                                               @Valid @RequestBody VehiclePositionRequest position) {
        return service.updateTripPosition(tripId, position);
    }

    @GetMapping("/families/{familyId}/trip")
    public List<DemoTripResponse.FamilyEstimate> familyTrip(@PathVariable String familyId) {
        return service.familyTrips(familyId);
    }

    @GetMapping("/families/{familyId}/alerts")
    public List<DriverAlertResponse> familyAlerts(@PathVariable String familyId) {
        return service.familyAlerts(familyId);
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/families/{familyId}/alerts/{alertId}")
    public void dismissFamilyAlert(@PathVariable String familyId, @PathVariable String alertId) {
        service.dismissFamilyAlert(familyId, alertId);
    }

    @PostMapping("/trips/{tripId}/alerts")
    public DriverAlertResponse publishAlert(@PathVariable String tripId, @Valid @RequestBody DriverAlertRequest request) {
        return service.publishAlert(tripId, request);
    }
}
