package com.autodetailflow.service;

import com.autodetailflow.model.Appointment;
import com.autodetailflow.model.BlockedTime;
import com.autodetailflow.repository.BlockedTimeRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AvailabilityService {

    private final BlockedTimeRepository blockedTimeRepository;

    // In-memory storage for existing unit tests.
    private final List<BlockedTime> blockedTimes = new ArrayList<>();

    // Constructor for unit tests.
    public AvailabilityService() {
        this.blockedTimeRepository = null;
    }

    // Constructor for database storage.
    @Autowired
    public AvailabilityService(
            BlockedTimeRepository blockedTimeRepository) {

        this.blockedTimeRepository = blockedTimeRepository;
    }

    // Checks whether an appointment should block a time slot.
    public boolean blocksAvailability(String status) {

        if (status == null) {
            return false;
        }

        return status.equalsIgnoreCase("Pending")
                || status.equalsIgnoreCase("Scheduled")
                || status.equalsIgnoreCase("Confirmed")
                || status.equalsIgnoreCase("Awaiting Payment");
    }

    // Checks whether two appointments overlap.
    public boolean isTimeAvailable(
            LocalDateTime requestedStart,
            int durationMinutes,
            LocalDateTime existingStart,
            int existingDurationMinutes) {

        LocalDateTime requestedEnd =
                requestedStart.plusMinutes(durationMinutes);

        LocalDateTime existingEnd =
                existingStart.plusMinutes(existingDurationMinutes);

        return !requestedStart.isBefore(existingEnd)
                || !requestedEnd.isAfter(existingStart);
    }

    // Adds an unavailable time period.
    @Transactional
    public synchronized void blockTime(
            LocalDateTime start,
            LocalDateTime end) {

        if (start == null || end == null || !start.isBefore(end)) {
            throw new IllegalArgumentException(
                    "Blocked time must have a valid start and end"
            );
        }

        // Save blocked time permanently in the database.
        if (blockedTimeRepository != null) {

            if (!blockedTimeRepository.existsByStartAndEnd(
                    start, end)) {

                blockedTimeRepository.save(
                        new BlockedTime(start, end)
                );
            }

            return;
        }

        // In-memory storage for unit tests.
        for (BlockedTime block : blockedTimes) {

            if (block.getStart().equals(start)
                    && block.getEnd().equals(end)) {
                return;
            }
        }

        blockedTimes.add(new BlockedTime(start, end));
    }

    // Removes a previously blocked time period.
    @Transactional
    public synchronized boolean unblockTime(
            LocalDateTime start,
            LocalDateTime end) {

        // Remove blocked time permanently from the database.
        if (blockedTimeRepository != null) {

            return blockedTimeRepository.deleteByStartAndEnd(
                    start, end
            ) > 0;
        }

        // In-memory removal for unit tests.
        return blockedTimes.removeIf(block ->
                block.getStart().equals(start)
                        && block.getEnd().equals(end)
        );
    }

    // Checks whether a requested appointment overlaps blocked time.
    public synchronized boolean isBlocked(
            LocalDateTime requestedStart,
            int durationMinutes) {

        if (requestedStart == null || durationMinutes <= 0) {

            throw new IllegalArgumentException(
                    "Invalid requested appointment time"
            );
        }

        LocalDateTime requestedEnd =
                requestedStart.plusMinutes(durationMinutes);

        // Check permanently stored blocked times.
        if (blockedTimeRepository != null) {

            return blockedTimeRepository
                    .existsByStartLessThanAndEndGreaterThan(
                            requestedEnd,
                            requestedStart
                    );
        }

        // Check in-memory blocked times for unit tests.
        for (BlockedTime block : blockedTimes) {

            if (requestedStart.isBefore(block.getEnd())
                    && requestedEnd.isAfter(block.getStart())) {

                return true;
            }
        }

        return false;
    }

    // Generates available appointment times.
    public List<LocalDateTime> getAvailableTimes(
            LocalDateTime openingTime,
            LocalDateTime closingTime,
            int durationMinutes,
            List<LocalDateTime> existingStarts,
            List<Integer> existingDurations) {

        List<LocalDateTime> availableTimes = new ArrayList<>();

        if (durationMinutes <= 0
                || existingStarts.size() != existingDurations.size()) {

            throw new IllegalArgumentException(
                    "Invalid appointment data"
            );
        }

        LocalDateTime currentTime = openingTime;

        while (!currentTime.plusMinutes(durationMinutes)
                .isAfter(closingTime)) {

            boolean available = true;

            // Check existing appointments.
            for (int i = 0; i < existingStarts.size(); i++) {

                if (!isTimeAvailable(
                        currentTime,
                        durationMinutes,
                        existingStarts.get(i),
                        existingDurations.get(i))) {

                    available = false;
                    break;
                }
            }

            // Check employee-blocked periods.
            if (available && isBlocked(
                    currentTime, durationMinutes)) {

                available = false;
            }

            if (available) {
                availableTimes.add(currentTime);
            }

            currentTime = currentTime.plusMinutes(durationMinutes);
        }

        return availableTimes;
    }

    // Generates available times using actual Appointment objects.
    public List<LocalDateTime> getAvailableTimesForAppointments(
            LocalDateTime openingTime,
            LocalDateTime closingTime,
            int durationMinutes,
            List<Appointment> appointments) {

        List<LocalDateTime> existingStarts = new ArrayList<>();
        List<Integer> existingDurations = new ArrayList<>();

        for (Appointment appointment : appointments) {

            if (blocksAvailability(appointment.getStatus())) {

                existingStarts.add(
                        appointment.getAppointmentDateTime()
                );

                existingDurations.add(
                        appointment.getDetailingPackage()
                                .getPackageDuration()
                );
            }
        }

        return getAvailableTimes(
                openingTime,
                closingTime,
                durationMinutes,
                existingStarts,
                existingDurations
        );
    }
}