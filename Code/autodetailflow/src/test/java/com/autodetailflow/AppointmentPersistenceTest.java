
package com.autodetailflow;

import com.autodetailflow.model.Appointment;
import com.autodetailflow.model.DetailingPackage;
import com.autodetailflow.model.User;
import com.autodetailflow.model.Vehicle;

import com.autodetailflow.repository.AppointmentRepository;
import com.autodetailflow.repository.UserRepository;
import com.autodetailflow.repository.VehicleRepository;
import com.autodetailflow.repository.DetailingPackageRepository;

import com.autodetailflow.service.AppointmentService;
import com.autodetailflow.service.AvailabilityService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
public class AppointmentPersistenceTest {

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private DetailingPackageRepository packageRepository;

    private AppointmentService appointmentService;

    @BeforeEach
    public void setUp() {

        AvailabilityService availabilityService =
                new AvailabilityService();

        appointmentService = new AppointmentService(
                availabilityService,
                appointmentRepository,
                userRepository,
                vehicleRepository,
                packageRepository
        );
    }

    // Creates a booking with database-generated IDs
    private Appointment createAppointment(
            LocalDateTime dateTime,
            String customerName) {

        User customer = new User(
                0,
                customerName,
                "customer@example.com",
                "6195551234",
                "Customer"
        );

        Vehicle vehicle = new Vehicle(
                0,
                customer,
                "Nissan",
                "Altima",
                2017,
                "Sedan"
        );

        DetailingPackage detailingPackage =
                new DetailingPackage(
                        2,
                        "Full Interior",
                        "Complete interior detailing",
                        179.00,
                        120
                );

        Appointment appointment = new Appointment(
                0,
                customer,
                vehicle,
                detailingPackage,
                dateTime,
                "123 Main Street, San Diego, CA"
        );

        appointment.setBookedPrice(179.00);

        return appointment;
    }

    @Test
    public void testAppointmentSavedToDatabase() {

        Appointment appointment = createAppointment(
                LocalDateTime.now().plusDays(5).withHour(11),
                "Carlos Garcia"
        );

        appointmentService.addAppointment(appointment);

        assertEquals(1, appointmentRepository.count());
        assertEquals(1, userRepository.count());
        assertEquals(1, vehicleRepository.count());

        assertTrue(appointment.getAppointmentId() > 0);
        assertTrue(appointment.getUser().getUserId() > 0);
        assertTrue(appointment.getVehicle().getVehicleId() > 0);
    }

    @Test
    public void testAppointmentCanBeRetrieved() {

        Appointment appointment = createAppointment(
                LocalDateTime.now().plusDays(6).withHour(11),
                "Carlos Garcia"
        );

        appointmentService.addAppointment(appointment);

        Appointment saved =
                appointmentService.getAppointmentById(
                        appointment.getAppointmentId()
                );

        assertEquals("Carlos Garcia", saved.getUser().getName());
        assertEquals("Nissan", saved.getVehicle().getMake());
        assertEquals("Pending", saved.getStatus());
    }

    @Test
    public void testBookedPricePreserved() {

        Appointment appointment = createAppointment(
                LocalDateTime.now().plusDays(7).withHour(11),
                "Carlos Garcia"
        );

        appointmentService.addAppointment(appointment);

        Appointment saved =
                appointmentRepository.findById(
                        appointment.getAppointmentId()
                ).orElseThrow();

        assertEquals(
                179.00,
                saved.getBookedPrice(),
                0.001
        );

        assertEquals(
                179.00,
                saved.getDetailingPackage().getPackagePrice(),
                0.001
        );
    }

    @Test
    public void testConfirmationSaved() {

        Appointment appointment = createAppointment(
                LocalDateTime.now().plusDays(8).withHour(11),
                "Carlos Garcia"
        );

        appointmentService.addAppointment(appointment);

        appointmentService.confirmAppointment(
                appointment.getAppointmentId()
        );

        Appointment saved =
                appointmentRepository.findById(
                        appointment.getAppointmentId()
                ).orElseThrow();

        assertEquals("Confirmed", saved.getStatus());
    }

    @Test
    public void testDeclineSaved() {

        Appointment appointment = createAppointment(
                LocalDateTime.now().plusDays(9).withHour(11),
                "Carlos Garcia"
        );

        appointmentService.addAppointment(appointment);

        appointmentService.declineAppointment(
                appointment.getAppointmentId()
        );

        Appointment saved =
                appointmentRepository.findById(
                        appointment.getAppointmentId()
                ).orElseThrow();

        assertEquals("Declined", saved.getStatus());
    }

    @Test
    public void testOverlappingBookingRejected() {

        LocalDateTime dateTime =
                LocalDateTime.now().plusDays(10).withHour(11);

        Appointment first =
                createAppointment(dateTime, "Carlos Garcia");

        Appointment second =
                createAppointment(
                        dateTime.plusHours(1),
                        "Jane Smith"
                );

        appointmentService.addAppointment(first);

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.addAppointment(second)
        );

        assertEquals(1, appointmentRepository.count());
    }

    @Test
    public void testTwoBookingsHaveDifferentIds() {

        LocalDateTime dateTime =
                LocalDateTime.now().plusDays(11).withHour(9);

        Appointment first =
                createAppointment(dateTime, "Carlos Garcia");

        Appointment second =
                createAppointment(
                        dateTime.plusHours(3),
                        "Jane Smith"
                );

        appointmentService.addAppointment(first);
        appointmentService.addAppointment(second);

        assertNotEquals(
                first.getAppointmentId(),
                second.getAppointmentId()
        );

        assertNotEquals(
                first.getUser().getUserId(),
                second.getUser().getUserId()
        );

        assertNotEquals(
                first.getVehicle().getVehicleId(),
                second.getVehicle().getVehicleId()
        );

        assertEquals(2, appointmentRepository.count());
    }
}
