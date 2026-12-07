package fr.transport.suivi.demo.api;

import java.util.List;

public record DemoTripResponse(
        String id,
        String name,
        String type,
        String status,
        List<DemoChild> children,
        double latitude,
        double longitude,
        List<FamilyEstimate> familyEstimates) {
    public record FamilyEstimate(String tripId, String tripName, String type, String familyId, String familyName, List<String> childNames,
                                 double latitude, double longitude, int minutesRemaining, int stopOrder) {}
}
