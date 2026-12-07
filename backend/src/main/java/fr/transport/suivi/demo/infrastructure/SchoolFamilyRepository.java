package fr.transport.suivi.demo.infrastructure;

import fr.transport.suivi.demo.domain.SchoolFamily;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SchoolFamilyRepository extends JpaRepository<SchoolFamily, String> {}
