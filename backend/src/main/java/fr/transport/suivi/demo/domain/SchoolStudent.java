package fr.transport.suivi.demo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "school_student")
public class SchoolStudent {
    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "family_id", nullable = false)
    private SchoolFamily family;

    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;

    @Column(nullable = false)
    private int age;

    @Column(name = "school_class", nullable = false, length = 60)
    private String schoolClass;

    @Column(name = "home_address", length = 200)
    private String homeAddress;

    protected SchoolStudent() {}

    public SchoolStudent(String id, SchoolFamily family, String firstName, String lastName, int age,
                         String schoolClass, String homeAddress) {
        this.id = id;
        this.family = family;
        this.firstName = firstName;
        this.lastName = lastName;
        this.age = age;
        this.schoolClass = schoolClass;
        this.homeAddress = homeAddress;
    }

    public String getId() { return id; }
    public SchoolFamily getFamily() { return family; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public int getAge() { return age; }
    public String getSchoolClass() { return schoolClass; }
    public String getHomeAddress() { return homeAddress; }
    public void setHomeAddress(String homeAddress) { this.homeAddress = homeAddress; }
    public void updateDetails(String firstName, String lastName, int age, String schoolClass, String homeAddress) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.age = age;
        this.schoolClass = schoolClass;
        this.homeAddress = homeAddress;
    }
}
