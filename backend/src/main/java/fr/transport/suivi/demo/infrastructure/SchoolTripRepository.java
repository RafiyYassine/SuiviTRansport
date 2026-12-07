package fr.transport.suivi.demo.infrastructure;

import fr.transport.suivi.demo.domain.SchoolTrip;
import fr.transport.suivi.demo.domain.TripStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SchoolTripRepository extends JpaRepository<SchoolTrip, String> {
    boolean existsByStatusAndIdNot(TripStatus status, String id);
}
