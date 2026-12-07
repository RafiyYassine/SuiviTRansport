package fr.transport.suivi.demo.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "school_trip")
public class SchoolTrip {
    @Id
    private String id;
    @Column(nullable = false, length = 100)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TripType type;
    @Enumerated(EnumType.STRING)
    @Column(name = "trip_status", length = 20)
    private TripStatus status = TripStatus.PLANNED;
    @ElementCollection
    @CollectionTable(name = "school_trip_children")
    @Column(name = "child_id", nullable = false)
    @OrderColumn(name = "stop_order")
    private List<String> childIds = new ArrayList<>();

    protected SchoolTrip() {}

    public SchoolTrip(String id, String name, TripType type, List<String> childIds) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.status = TripStatus.PLANNED;
        this.childIds = new ArrayList<>(childIds);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public TripType getType() { return type; }
    public TripStatus getStatus() { return status == null ? TripStatus.PLANNED : status; }
    public void setStatus(TripStatus status) { this.status = status; }
    public List<String> getChildIds() { return childIds; }
    public void setChildIds(List<String> childIds) { this.childIds.clear(); this.childIds.addAll(childIds); }
}
