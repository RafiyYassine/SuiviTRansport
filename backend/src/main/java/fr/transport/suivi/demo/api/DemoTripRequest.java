package fr.transport.suivi.demo.api;

import jakarta.validation.constraints.Size;
import java.util.List;

public record DemoTripRequest(@Size(max = 100) List<String> childIds) {
    public DemoTripRequest { if (childIds == null) childIds = List.of(); }
}
