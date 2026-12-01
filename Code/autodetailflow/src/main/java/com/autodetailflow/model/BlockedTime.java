package com.autodetailflow.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "blocked_times",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"start_time", "end_time"}
        )
)
public class BlockedTime {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "blocked_time_id")
    private Integer blockedTimeId;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime start;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime end;

    // Required by JPA
    public BlockedTime() {
    }

    // Creates a blocked appointment period
    public BlockedTime(
            LocalDateTime start,
            LocalDateTime end) {

        this.start = start;
        this.end = end;
    }

    public Integer getBlockedTimeId() {
        return blockedTimeId;
    }

    public void setBlockedTimeId(Integer blockedTimeId) {
        this.blockedTimeId = blockedTimeId;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public void setStart(LocalDateTime start) {
        this.start = start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    public void setEnd(LocalDateTime end) {
        this.end = end;
    }
}