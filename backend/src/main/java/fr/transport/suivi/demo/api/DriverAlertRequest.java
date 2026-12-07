package fr.transport.suivi.demo.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DriverAlertRequest(
        @NotBlank @Size(max = 240) String message,
        @Min(1) @Max(180) int delayMinutes) {}
