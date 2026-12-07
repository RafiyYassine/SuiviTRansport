package fr.transport.suivi.demo.api;

import java.time.Instant;

public record DriverAlertResponse(String id, String tripId, String tripName, String message,
                                  int delayMinutes, Instant createdAt) {}
