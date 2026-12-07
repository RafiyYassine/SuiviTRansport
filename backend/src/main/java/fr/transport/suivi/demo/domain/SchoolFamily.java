package fr.transport.suivi.demo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "school_family")
public class SchoolFamily {
    @Id
    private String id;

    @Column(name = "parent_first_name", nullable = false, length = 80)
    private String parentFirstName;

    @Column(name = "parent_last_name", nullable = false, length = 80)
    private String parentLastName;

    protected SchoolFamily() {}

    public SchoolFamily(String id, String parentFirstName, String parentLastName) {
        this.id = id;
        this.parentFirstName = parentFirstName;
        this.parentLastName = parentLastName;
    }

    public String getId() { return id; }
    public String getParentFirstName() { return parentFirstName; }
    public String getParentLastName() { return parentLastName; }
    public String getDisplayName() { return parentFirstName + " " + parentLastName; }
    public void setParentNames(String firstName, String lastName) {
        this.parentFirstName = firstName;
        this.parentLastName = lastName;
    }
}
