package fr.transport.suivi.demo.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record StudentRegistrationRequest(
        @NotBlank @Size(max = 80) String parentFirstName,
        @NotBlank @Size(max = 80) String parentLastName,
        @NotNull @Min(1) @Max(10) Integer numberOfChildren,
        @NotEmpty @Size(max = 10) List<@Valid ChildRegistration> children) {

    public record ChildRegistration(
            @Size(max = 36) String id,
            @NotBlank @Size(max = 80) String firstName,
            @NotBlank @Size(max = 80) String lastName,
            @Min(1) @Max(18) int age,
            @NotBlank @Size(max = 60) String schoolClass,
            @NotBlank @Size(max = 200) String homeAddress) {}
}
