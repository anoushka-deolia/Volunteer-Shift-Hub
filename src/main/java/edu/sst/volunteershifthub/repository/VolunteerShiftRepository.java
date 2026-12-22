package edu.sst.volunteershifthub.repository;

import edu.sst.volunteershifthub.entity.VolunteerShift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface VolunteerShiftRepository extends JpaRepository<VolunteerShift, Long> {

    /** Listings with a tag that matches the whole tag, ignoring case. Each listing appears once. */
    @Query("""
            select distinct s from VolunteerShift s
            join s.tags t
            where lower(t) = lower(:tag)
            order by s.id
            """)
    List<VolunteerShift> findDistinctByTag(@Param("tag") String tag);

    /** Derived query: navigates VolunteerShift.owner -> OrganizerProfile.id. */
    List<VolunteerShift> findByOwner_Id(Long ownerId);
}
