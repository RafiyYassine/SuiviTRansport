package fr.transport.suivi.demo.api;

public record DemoChild(
        String id,
        String name,
        String familyId,
        String familyName,
        String school,
        String firstName,
        String lastName,
        int age,
        String schoolClass,
        String homeAddress,
        String parentFirstName,
        String parentLastName) {}
