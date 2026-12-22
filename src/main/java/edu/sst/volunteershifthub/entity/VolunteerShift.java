package edu.sst.volunteershifthub.entity;

import jakarta.persistence.*;

import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "volunteer_shifts")
public class VolunteerShift {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    /** Free text holding the assignment and meeting details (time, meeting point, etc.). */
    @Column(length = 2000)
    private String description;

    @ElementCollection
    @CollectionTable(name = "volunteer_shift_tags", joinColumns = @JoinColumn(name = "shift_id"))
    @Column(name = "tag", nullable = false)
    private Set<String> tags = new LinkedHashSet<>();

    /** The organizer profile that owns this listing. Every shift must have one. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private OrganizerProfile owner;

    public Long getId() { return id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Set<String> getTags() { return tags; }
    public void setTags(Set<String> tags) {
        this.tags.clear();
        if (tags != null) this.tags.addAll(tags);
    }

    public OrganizerProfile getOwner() { return owner; }
    public void setOwner(OrganizerProfile owner) { this.owner = owner; }
}
