package com.autodetailflow;

import com.autodetailflow.repository.BlockedTimeRepository;
import com.autodetailflow.service.AvailabilityService;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class BlockedTimePersistenceTest {

    @Autowired
    private AvailabilityService availabilityService;

    @Autowired
    private BlockedTimeRepository blockedTimeRepository;

    private final LocalDateTime start =
            LocalDateTime.of(2030, 1, 10, 9, 0);

    private final LocalDateTime end =
            LocalDateTime.of(2030, 1, 10, 11, 0);

    @BeforeEach
    void setUp() {
        blockedTimeRepository.deleteAll();
    }

    // Test 1: Blocked time is saved in the database.
    @Test
    void testBlockedTimeSaved() {

        availabilityService.blockTime(start, end);

        assertEquals(1, blockedTimeRepository.count());

        assertTrue(
                blockedTimeRepository.existsByStartAndEnd(
                        start, end
                )
        );
    }

    // Test 2: A new service instance can retrieve saved blocked time.
    @Test
    void testBlockedTimeRetrievedByNewService() {

        availabilityService.blockTime(start, end);

        AvailabilityService newService =
                new AvailabilityService(blockedTimeRepository);

        assertTrue(newService.isBlocked(start, 120));
    }

    // Test 3: Identical blocked periods are not duplicated.
    @Test
    void testDuplicateBlockedTimePrevented() {

        availabilityService.blockTime(start, end);
        availabilityService.blockTime(start, end);

        assertEquals(1, blockedTimeRepository.count());
    }

    // Test 4: Overlapping appointments are blocked.
    @Test
    void testOverlappingAppointmentBlocked() {

        availabilityService.blockTime(start, end);

        assertTrue(
                availabilityService.isBlocked(
                        start.plusHours(1), 120
                )
        );
    }

    // Test 5: Non-overlapping appointments remain available.
    @Test
    void testNonOverlappingAppointmentAvailable() {

        availabilityService.blockTime(start, end);

        assertFalse(
                availabilityService.isBlocked(end, 120)
        );
    }

    // Test 6: Unblocking permanently removes the database record.
    @Test
    void testUnblockRemovesDatabaseRecord() {

        availabilityService.blockTime(start, end);

        assertTrue(
                availabilityService.unblockTime(start, end)
        );

        assertEquals(0, blockedTimeRepository.count());

        AvailabilityService newService =
                new AvailabilityService(blockedTimeRepository);

        assertFalse(newService.isBlocked(start, 120));
    }

    // Test 7: Unblocking a nonexistent period returns false.
    @Test
    void testUnblockNonexistentTime() {

        assertFalse(
                availabilityService.unblockTime(start, end)
        );
    }

    // Test 8: Invalid blocked periods are rejected.
    @Test
    void testInvalidBlockedTimeRejected() {

        assertThrows(
                IllegalArgumentException.class,
                () -> availabilityService.blockTime(end, start)
        );

        assertEquals(0, blockedTimeRepository.count());
    }

    // Test 9: Blocked times are excluded from customer availability.
    @Test
    void testBlockedTimeExcludedFromAvailability() {

        availabilityService.blockTime(start, end);

        List<LocalDateTime> availableTimes =
                availabilityService.getAvailableTimes(
                        start,
                        start.toLocalDate().atTime(17, 0),
                        120,
                        List.of(),
                        List.of()
                );

        assertFalse(availableTimes.contains(start));

        assertTrue(availableTimes.contains(end));

        assertEquals(3, availableTimes.size());
    }
}