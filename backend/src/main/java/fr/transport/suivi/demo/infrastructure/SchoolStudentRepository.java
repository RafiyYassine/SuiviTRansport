package fr.transport.suivi.demo.infrastructure;

import fr.transport.suivi.demo.domain.SchoolStudent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SchoolStudentRepository extends JpaRepository<SchoolStudent, String> {}
