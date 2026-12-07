package fr.transport.suivi.demo.api;

import fr.transport.suivi.demo.domain.TripType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SchoolTripCreateRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull TripType type) {}
