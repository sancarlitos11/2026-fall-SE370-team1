package com.autodetailflow.repository;

import com.autodetailflow.model.BlockedTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface BlockedTimeRepository
        extends JpaRepository<BlockedTime, Integer> {

    // Checks whether an identical blocked period exists.
    boolean existsByStartAndEnd(
            LocalDateTime start,
            LocalDateTime end
    );

    // Checks whether a requested appointment overlaps blocked time.
    boolean existsByStartLessThanAndEndGreaterThan(
            LocalDateTime requestedEnd,
            LocalDateTime requestedStart
    );

    // Removes a specific blocked appointment period.
    long deleteByStartAndEnd(
            LocalDateTime start,
            LocalDateTime end
    );
}