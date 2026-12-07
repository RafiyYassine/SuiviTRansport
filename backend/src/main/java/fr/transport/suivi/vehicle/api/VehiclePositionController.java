package fr.transport.suivi.vehicle.api;

import fr.transport.suivi.demo.application.DemoTransportService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/vehicles")
public class VehiclePositionController {
    private final DemoTransportService positionService;

    public VehiclePositionController(DemoTransportService positionService) {
        this.positionService = positionService;
    }

    @PutMapping("/{vehicleId}/position")
    public VehiclePositionRequest updatePosition(
            @PathVariable String vehicleId,
            @Valid @RequestBody VehiclePositionRequest position) {
        return positionService.updatePosition(position);
    }
}
