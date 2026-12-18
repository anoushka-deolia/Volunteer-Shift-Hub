package edu.sst.volunteershifthub.entity;

import jakarta.persistence.*;

import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "organizer_profiles")
public class OrganizerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String organizationName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(length = 2000)
    private String mission;

    @ElementCollection
    @CollectionTable(name = "organizer_profile_causes", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "cause", nullable = false)
    private Set<String> causes = new LinkedHashSet<>();

    public Long getId() { return id; }

    public String getOrganizationName() { return organizationName; }
    public void setOrganizationName(String organizationName) { this.organizationName = organizationName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getMission() { return mission; }
    public void setMission(String mission) { this.mission = mission; }

    public Set<String> getCauses() { return causes; }
    public void setCauses(Set<String> causes) {
        this.causes.clear();
        if (causes != null) this.causes.addAll(causes);
    }
}
