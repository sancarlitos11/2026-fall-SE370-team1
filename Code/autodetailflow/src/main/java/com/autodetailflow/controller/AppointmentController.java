package com.autodetailflow.controller;

import com.autodetailflow.model.Appointment;
import com.autodetailflow.model.User;
import com.autodetailflow.model.Vehicle;
import com.autodetailflow.model.DetailingPackage;
import com.autodetailflow.service.AppointmentService;
import com.autodetailflow.service.CheckoutService;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    @Autowired
private CheckoutService checkoutService;

    // Used only when running the in-memory unit tests
    private final AtomicInteger nextId = new AtomicInteger(1);

    // Server-side vehicle classification catalog
    private static final Map<String, String> vehicleCatalog =
            createVehicleCatalog();

    public AppointmentController(
            AppointmentService appointmentService) {

        this.appointmentService = appointmentService;
    }

    private static Map<String, String> createVehicleCatalog() {

        Map<String, String> catalog = new HashMap<>();

        registerVehicles(catalog, "Acura", "Sedan",
                "Integra", "TLX");
        registerVehicles(catalog, "Acura", "Small SUV",
                "RDX");
        registerVehicles(catalog, "Acura", "Large SUV",
                "MDX");

        registerVehicles(catalog, "BMW", "Coupe",
                "2 Series", "4 Series");
        registerVehicles(catalog, "BMW", "Sedan",
                "3 Series", "5 Series");
        registerVehicles(catalog, "BMW", "Small SUV",
                "X1", "X3");
        registerVehicles(catalog, "BMW", "Large SUV",
                "X5", "X7");

        registerVehicles(catalog, "Chevrolet", "Sedan",
                "Malibu");
        registerVehicles(catalog, "Chevrolet", "Coupe",
                "Camaro", "Corvette");
        registerVehicles(catalog, "Chevrolet", "Small SUV",
                "Trax", "Equinox", "Blazer");
        registerVehicles(catalog, "Chevrolet", "Large SUV",
                "Traverse", "Tahoe", "Suburban");
        registerVehicles(catalog, "Chevrolet", "Truck",
                "Colorado", "Silverado");

        registerVehicles(catalog, "Dodge", "Sedan",
                "Charger");
        registerVehicles(catalog, "Dodge", "Coupe",
                "Challenger");
        registerVehicles(catalog, "Dodge", "Large SUV",
                "Durango");
        registerVehicles(catalog, "Dodge", "Van",
                "Grand Caravan");

        registerVehicles(catalog, "Ford", "Coupe",
                "Mustang");
        registerVehicles(catalog, "Ford", "Small SUV",
                "Escape", "Bronco Sport");
        registerVehicles(catalog, "Ford", "Large SUV",
                "Bronco", "Explorer", "Expedition");
        registerVehicles(catalog, "Ford", "Truck",
                "Maverick", "Ranger", "F-150", "F-250");
        registerVehicles(catalog, "Ford", "Van",
                "Transit");

        registerVehicles(catalog, "Honda", "Sedan",
                "Civic", "Accord");
        registerVehicles(catalog, "Honda", "Small SUV",
                "HR-V", "CR-V");
        registerVehicles(catalog, "Honda", "Large SUV",
                "Passport", "Pilot");
        registerVehicles(catalog, "Honda", "Truck",
                "Ridgeline");
        registerVehicles(catalog, "Honda", "Van",
                "Odyssey");

        registerVehicles(catalog, "Hyundai", "Sedan",
                "Elantra", "Sonata");
        registerVehicles(catalog, "Hyundai", "Small SUV",
                "Venue", "Kona", "Tucson");
        registerVehicles(catalog, "Hyundai", "Large SUV",
                "Santa Fe", "Palisade");
        registerVehicles(catalog, "Hyundai", "Truck",
                "Santa Cruz");

        registerVehicles(catalog, "Jeep", "Small SUV",
                "Compass", "Cherokee");
        registerVehicles(catalog, "Jeep", "Large SUV",
                "Grand Cherokee", "Wrangler", "Wagoneer");
        registerVehicles(catalog, "Jeep", "Truck",
                "Gladiator");

        registerVehicles(catalog, "Kia", "Sedan",
                "Forte", "K4", "K5");
        registerVehicles(catalog, "Kia", "Small SUV",
                "Seltos", "Sportage");
        registerVehicles(catalog, "Kia", "Large SUV",
                "Sorento", "Telluride");
        registerVehicles(catalog, "Kia", "Van",
                "Carnival");

        registerVehicles(catalog, "Lexus", "Sedan",
                "IS", "ES");
        registerVehicles(catalog, "Lexus", "Coupe",
                "RC");
        registerVehicles(catalog, "Lexus", "Small SUV",
                "UX", "NX");
        registerVehicles(catalog, "Lexus", "Large SUV",
                "RX", "GX", "LX");

        registerVehicles(catalog, "Mazda", "Sedan",
                "Mazda3", "Mazda6");
        registerVehicles(catalog, "Mazda", "Coupe",
                "MX-5 Miata");
        registerVehicles(catalog, "Mazda", "Small SUV",
                "CX-30", "CX-5", "CX-50");
        registerVehicles(catalog, "Mazda", "Large SUV",
                "CX-9", "CX-90");

        registerVehicles(catalog, "Mercedes-Benz", "Sedan",
                "C-Class", "E-Class", "CLA");
        registerVehicles(catalog, "Mercedes-Benz", "Small SUV",
                "GLA", "GLB", "GLC");
        registerVehicles(catalog, "Mercedes-Benz", "Large SUV",
                "GLE", "GLS");

        registerVehicles(catalog, "Nissan", "Sedan",
                "Versa", "Sentra", "Altima", "Maxima");
        registerVehicles(catalog, "Nissan", "Coupe",
                "Z");
        registerVehicles(catalog, "Nissan", "Small SUV",
                "Kicks", "Rogue", "Murano");
        registerVehicles(catalog, "Nissan", "Large SUV",
                "Pathfinder", "Armada");
        registerVehicles(catalog, "Nissan", "Truck",
                "Frontier", "Titan");

        registerVehicles(catalog, "Ram", "Truck",
                "1500", "2500", "3500");
        registerVehicles(catalog, "Ram", "Van",
                "ProMaster");

        registerVehicles(catalog, "Subaru", "Sedan",
                "Impreza", "Legacy");
        registerVehicles(catalog, "Subaru", "Coupe",
                "BRZ");
        registerVehicles(catalog, "Subaru", "Small SUV",
                "Crosstrek", "Forester", "Outback");
        registerVehicles(catalog, "Subaru", "Large SUV",
                "Ascent");

        registerVehicles(catalog, "Tesla", "Sedan",
                "Model 3", "Model S");
        registerVehicles(catalog, "Tesla", "Small SUV",
                "Model Y");
        registerVehicles(catalog, "Tesla", "Large SUV",
                "Model X");
        registerVehicles(catalog, "Tesla", "Truck",
                "Cybertruck");

        registerVehicles(catalog, "Toyota", "Sedan",
                "Corolla", "Camry", "Prius");
        registerVehicles(catalog, "Toyota", "Coupe",
                "GR86", "Supra");
        registerVehicles(catalog, "Toyota", "Small SUV",
                "Corolla Cross", "RAV4");
        registerVehicles(catalog, "Toyota", "Large SUV",
                "Highlander", "Grand Highlander",
                "4Runner", "Sequoia", "Land Cruiser");
        registerVehicles(catalog, "Toyota", "Truck",
                "Tacoma", "Tundra");
        registerVehicles(catalog, "Toyota", "Van",
                "Sienna");

        registerVehicles(catalog, "Volkswagen", "Sedan",
                "Jetta", "Passat", "Golf");
        registerVehicles(catalog, "Volkswagen", "Small SUV",
                "Taos", "Tiguan", "ID.4");
        registerVehicles(catalog, "Volkswagen", "Large SUV",
                "Atlas");

        return Map.copyOf(catalog);
    }

    // Registers vehicle models under a specific type
    private static void registerVehicles(
            Map<String, String> catalog,
            String make,
            String type,
            String... models) {

        for (String model : models) {

            String key = normalizeVehicleName(make)
                    + "|" + normalizeVehicleName(model);

            catalog.put(key, type);
        }
    }

    // Normalizes vehicle names for case-insensitive matching
    private static String normalizeVehicleName(String value) {

        return value.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
    }

    // Validates the submitted vehicle classification
    private String validateVehicleType(
            String make,
            String model,
            String submittedType) {

        String type = submittedType.trim();

        String[] validTypes = {
                "Coupe",
                "Sedan",
                "Small SUV",
                "Large SUV",
                "Truck",
                "Van"
        };

        String validatedType = null;

        for (String validType : validTypes) {

            if (validType.equalsIgnoreCase(type)) {

                validatedType = validType;
                break;
            }
        }

        if (validatedType == null) {

            throw new IllegalArgumentException(
                    "Invalid vehicle type"
            );
        }

        String key = normalizeVehicleName(make)
                + "|" + normalizeVehicleName(model);

        String expectedType = vehicleCatalog.get(key);

        // Recognized vehicles must match the catalog
        if (expectedType != null &&
                !expectedType.equals(validatedType)) {

            throw new IllegalArgumentException(
                    "Incorrect vehicle type. The selected " +
                    make + " " + model +
                    " must be classified as " +
                    expectedType + "."
            );
        }

        // Unlisted vehicles retain their manually selected type
        return expectedType != null
                ? expectedType
                : validatedType;
    }

    // Returns all appointment requests for employees
    @GetMapping
    public ResponseEntity<List<Appointment>> getAppointments() {

        List<Appointment> appointments =
                appointmentService.getAllAppointments();

        return ResponseEntity.ok(appointments);
    }

    // Returns the six detailing packages
    @GetMapping("/packages")
    public ResponseEntity<List<DetailingPackage>> getPackages() {

        List<DetailingPackage> packages = new ArrayList<>();

        for (int id = 1; id <= 6; id++) {

            packages.add(createPackage(id));
        }

        return ResponseEntity.ok(packages);
    }

    // Creates one of the six detailing packages
    private DetailingPackage createPackage(int packageId) {

        switch (packageId) {

            case 1:
                return new DetailingPackage(
                        1,
                        "Ceramic Package",
                        "Ceramic detailing package",
                        199.00,
                        240
                );

            case 2:
                return new DetailingPackage(
                        2,
                        "Full Interior",
                        "Complete interior detailing",
                        179.00,
                        120
                );

            case 3:
                return new DetailingPackage(
                        3,
                        "Full Exterior",
                        "Complete exterior detailing",
                        129.00,
                        120
                );

            case 4:
                return new DetailingPackage(
                        4,
                        "Elite Package",
                        "Elite detailing service",
                        279.00,
                        120
                );

            case 5:
                return new DetailingPackage(
                        5,
                        "Premium Package",
                        "Premium detailing service",
                        199.00,
                        120
                );

            case 6:
                return new DetailingPackage(
                        6,
                        "Deluxe Package",
                        "Deluxe detailing service",
                        169.00,
                        120
                );

            default:
                throw new IllegalArgumentException(
                        "Invalid detailing package"
                );
        }
    }

    // Confirms a pending appointment request
    @PatchMapping("/{id}/confirm")
    public ResponseEntity<Map<String, Object>> confirmAppointment(
            @PathVariable int id) {

        Map<String, Object> response = new HashMap<>();

        try {

            Appointment appointment =
                    appointmentService.confirmAppointment(id);

            response.put(
                    "message",
                    "Appointment confirmed successfully"
            );

            response.put(
                    "appointmentId",
                    appointment.getAppointmentId()
            );

            response.put(
                    "status",
                    appointment.getStatus()
            );

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException error) {

            response.put("message", error.getMessage());

            if ("Appointment not found".equals(error.getMessage())) {

                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(response);
            }

            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(response);
        }
    }

    // Declines a pending appointment request
    @PatchMapping("/{id}/decline")
    public ResponseEntity<Map<String, Object>> declineAppointment(
            @PathVariable int id) {

        Map<String, Object> response = new HashMap<>();

        try {

            Appointment appointment =
                    appointmentService.declineAppointment(id);

            response.put(
                    "message",
                    "Appointment declined successfully"
            );

            response.put(
                    "appointmentId",
                    appointment.getAppointmentId()
            );

            response.put(
                    "status",
                    appointment.getStatus()
            );

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException error) {

            response.put("message", error.getMessage());

            if ("Appointment not found".equals(error.getMessage())) {

                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(response);
            }

            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(response);
        }
    }

    // Cancels a confirmed or scheduled appointment
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<Map<String, Object>> cancelAppointment(
            @PathVariable int id) {

        Map<String, Object> response = new HashMap<>();

        try {

            Appointment appointment =
                    appointmentService.cancelAppointment(id);

            response.put(
                    "message",
                    "Appointment canceled successfully"
            );

            response.put(
                    "appointmentId",
                    appointment.getAppointmentId()
            );

            response.put(
                    "status",
                    appointment.getStatus()
            );

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException error) {

            response.put("message", error.getMessage());

            if ("Appointment not found".equals(error.getMessage())) {

                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(response);
            }

            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(response);
        }
    }
    // Marks a confirmed or scheduled appointment as completed
    @PatchMapping("/{id}/complete")
    public ResponseEntity<Map<String, Object>> completeAppointment(
            @PathVariable int id) {

        Map<String, Object> response = new HashMap<>();

        try {

            Appointment appointment =
                    appointmentService.completeAppointment(id);

            response.put(
                    "message",
                    "Appointment completed successfully"
            );

            response.put(
                    "appointmentId",
                    appointment.getAppointmentId()
            );

            response.put(
                    "status",
                    appointment.getStatus()
            );

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException error) {

            response.put("message", error.getMessage());

            if ("Appointment not found".equals(error.getMessage())) {

                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(response);
            }

            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(response);
        }
    }

    // Receives a new appointment request
    @PostMapping
    public ResponseEntity<Map<String, Object>> createAppointment(
            @RequestBody BookingRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {

            // Validate customer, vehicle, and service address
            validateBookingRequest(request);

            // Independently validate vehicle classification
            String validatedType = validateVehicleType(
                    request.getMake(),
                    request.getModel(),
                    request.getType()
            );

            // Get the selected package
            DetailingPackage detailingPackage =
                    createPackage(request.getPackageId());

            // Calculate price using the validated vehicle type
            double calculatedPrice =
                    detailingPackage.calculatePrice(
                            validatedType
                    );

            // Reject unavailable packages
            if (calculatedPrice < 0) {

                throw new IllegalArgumentException(
                        "This detailing package is not available " +
                        "for your vehicle type"
                );
            }

            LocalDateTime appointmentTime =
                    request.getAppointmentDateTime();

            // Do not allow appointments in the past
            if (appointmentTime.isBefore(LocalDateTime.now())) {

                throw new IllegalArgumentException(
                        "Cannot book an appointment in the past"
                );
            }

            // Business hours: 9:00 AM to 5:00 PM
            LocalDateTime openingTime =
                    appointmentTime.toLocalDate().atTime(9, 0);

            LocalDateTime closingTime =
                    appointmentTime.toLocalDate().atTime(17, 0);

            LocalDateTime appointmentEnd =
                    appointmentTime.plusMinutes(
                            detailingPackage.getPackageDuration()
                    );

            // Appointment must fit within business hours
            if (appointmentTime.isBefore(openingTime) ||
                    appointmentEnd.isAfter(closingTime)) {

                throw new IllegalArgumentException(
                        "Appointment must be within business hours"
                );
            }

            // Database records use generated IDs.
            // In-memory unit tests retain sequential IDs.
            int id;

            if (appointmentService.isDatabaseEnabled()) {

                id = 0;

            } else {

                id = nextId.getAndIncrement();
            }

            User customer = new User(
                    id,
                    request.getName(),
                    request.getEmail(),
                    request.getPhoneNumber(),
                    "Customer"
            );

            // Store the validated vehicle classification
            Vehicle vehicle = new Vehicle(
                    id,
                    customer,
                    request.getMake().trim(),
                    request.getModel().trim(),
                    request.getYear(),
                    validatedType
            );

            Appointment appointment = new Appointment(
                    id,
                    customer,
                    vehicle,
                    detailingPackage,
                    appointmentTime,
                    request.getServiceAddress().trim()
            );

            // Save the actual price charged for this booking
            appointment.setBookedPrice(calculatedPrice);

            // Reject overlaps and save the appointment
            // Redirect customers to Stripe when payments are enabled
if (checkoutService != null && checkoutService.isPaymentEnabled()) {

    Session session = checkoutService.startCheckout(appointment);

    response.put("message", "Checkout session created successfully");
    response.put("paymentRequired", true);
    response.put("checkoutUrl", session.getUrl());
    response.put("status", "Awaiting Payment");

    return ResponseEntity.status(HttpStatus.CREATED)
            .body(response);
}

// Original booking process when payments are disabled
appointmentService.addAppointment(appointment);

response.put("paymentRequired", false);

            response.put(
                    "message",
                    "Appointment request submitted successfully"
            );

            response.put(
                    "appointmentId",
                    appointment.getAppointmentId()
            );

            response.put(
                    "status",
                    appointment.getStatus()
            );

            response.put(
                    "serviceAddress",
                    appointment.getServiceAddress()
            );

            response.put(
                    "packageId",
                    detailingPackage.getPackageId()
            );

            response.put(
                    "packageName",
                    detailingPackage.getPackageName()
            );

            response.put(
                    "price",
                    calculatedPrice
            );

            response.put(
                    "duration",
                    detailingPackage.getPackageDuration()
            );

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(response);

        } catch (IllegalArgumentException error) {

    response.put("message", error.getMessage());

    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(response);

} catch (StripeException | IllegalStateException error) {

    response.put("message",
            "Unable to start online checkout. Please try again later.");

    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(response);
}
    }

    // Verifies a completed Stripe payment
@PostMapping("/payment/verify")
public ResponseEntity<Map<String, Object>> verifyPayment(
        @RequestParam("sessionId") String sessionId) {

    Map<String, Object> response = new HashMap<>();

    if (checkoutService == null ||
            !checkoutService.isPaymentEnabled()) {

        response.put("message", "Online payments are disabled");

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(response);
    }

    try {

        Appointment appointment =
                checkoutService.verifyPayment(sessionId);

        response.put("message", "Payment verified successfully");
        response.put("appointmentId", appointment.getAppointmentId());
        response.put("status", appointment.getStatus());
        response.put("paymentStatus", appointment.getPaymentStatus());
        response.put("price", appointment.getBookedPrice());

        return ResponseEntity.ok(response);

    } catch (IllegalArgumentException | IllegalStateException error) {

        response.put("message", "Unable to verify completed payment");

        return ResponseEntity.badRequest().body(response);

    } catch (StripeException error) {

        response.put("message", "Payment verification is temporarily unavailable");

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(response);
    }
}
    // Updates an existing appointment
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateAppointment(
            @PathVariable int id,
            @RequestBody BookingRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {

            // Make sure the appointment exists
            Appointment existingAppointment =
                    appointmentService.getAppointmentById(id);

            // Validate all required fields
            validateBookingRequest(request);

            // Validate the submitted vehicle classification
            String validatedType = validateVehicleType(
                    request.getMake(),
                    request.getModel(),
                    request.getType()
            );

            // Get the selected detailing package
            DetailingPackage updatedPackage =
                    createPackage(request.getPackageId());

            // Validate package and vehicle compatibility
            updatedPackage.calculatePrice(validatedType);

            // Create replacement customer and vehicle information.
            // SQLite generates IDs for these records.
            // This avoids changing other appointments that might
            // reference the original customer or vehicle.

            int customerId;
            int vehicleId;

            if (appointmentService.isDatabaseEnabled()) {

                customerId = 0;
                vehicleId = 0;

            } else {

                customerId =
                        existingAppointment.getUser().getUserId();

                vehicleId =
                        existingAppointment.getVehicle().getVehicleId();
            }

            User updatedCustomer = new User(
                    customerId,
                    request.getName().trim(),
                    request.getEmail().trim(),
                    request.getPhoneNumber().trim(),
                    "Customer"
            );

            Vehicle updatedVehicle = new Vehicle(
                    vehicleId,
                    updatedCustomer,
                    request.getMake().trim(),
                    request.getModel().trim(),
                    request.getYear(),
                    validatedType
            );

            // The service validates availability, preserves status,
            // calculates the appropriate price, and saves changes.

            Appointment updatedAppointment =
                    appointmentService.updateAppointment(
                            id,
                            updatedCustomer,
                            updatedVehicle,
                            updatedPackage,
                            request.getAppointmentDateTime(),
                            request.getServiceAddress().trim()
                    );

            response.put(
                    "message",
                    "Appointment updated successfully"
            );

            response.put(
                    "appointmentId",
                    updatedAppointment.getAppointmentId()
            );

            response.put(
                    "status",
                    updatedAppointment.getStatus()
            );

            response.put(
                    "serviceAddress",
                    updatedAppointment.getServiceAddress()
            );

            response.put(
                    "appointmentDateTime",
                    updatedAppointment.getAppointmentDateTime()
            );

            response.put(
                    "packageId",
                    updatedAppointment.getDetailingPackage()
                            .getPackageId()
            );

            response.put(
                    "packageName",
                    updatedAppointment.getDetailingPackage()
                            .getPackageName()
            );

            response.put(
                    "price",
                    updatedAppointment.getBookedPrice()
            );

            response.put(
                    "duration",
                    updatedAppointment.getDetailingPackage()
                            .getPackageDuration()
            );

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException error) {

            response.put("message", error.getMessage());

            if ("Appointment not found".equals(error.getMessage())) {

                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(response);
            }

            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(response);
        }
    }

    // Shared validation for creating and editing appointments
    private void validateBookingRequest(BookingRequest request) {

        if (request == null ||
                isBlank(request.getName()) ||
                isBlank(request.getEmail()) ||
                isBlank(request.getPhoneNumber()) ||
                isBlank(request.getMake()) ||
                isBlank(request.getModel()) ||
                isBlank(request.getType()) ||
                isBlank(request.getServiceAddress()) ||
                request.getYear() < 1900 ||
                request.getAppointmentDateTime() == null) {

            throw new IllegalArgumentException(
                    "Please complete all required fields"
            );
        }
    }

    private boolean isBlank(String value) {

        return value == null || value.trim().isEmpty();
    }

    // Information received from booking and editing forms
    public static class BookingRequest {

        private String name;
        private String email;
        private String phoneNumber;

        private String make;
        private String model;
        private int year;
        private String type;

        private String serviceAddress;

        private int packageId;
        private LocalDateTime appointmentDateTime;

        public BookingRequest() {
        }

        public String getName() {

            return name;
        }

        public void setName(String name) {

            this.name = name;
        }

        public String getEmail() {

            return email;
        }

        public void setEmail(String email) {

            this.email = email;
        }

        public String getPhoneNumber() {

            return phoneNumber;
        }

        public void setPhoneNumber(String phoneNumber) {

            this.phoneNumber = phoneNumber;
        }

        public String getMake() {

            return make;
        }

        public void setMake(String make) {

            this.make = make;
        }

        public String getModel() {

            return model;
        }

        public void setModel(String model) {

            this.model = model;
        }

        public int getYear() {

            return year;
        }

        public void setYear(int year) {

            this.year = year;
        }

        public String getType() {

            return type;
        }

        public void setType(String type) {

            this.type = type;
        }

        public String getServiceAddress() {

            return serviceAddress;
        }

        public void setServiceAddress(String serviceAddress) {

            this.serviceAddress = serviceAddress;
        }

        public int getPackageId() {

            return packageId;
        }

        public void setPackageId(int packageId) {

            this.packageId = packageId;
        }

        public LocalDateTime getAppointmentDateTime() {

            return appointmentDateTime;
        }

        public void setAppointmentDateTime(
                LocalDateTime appointmentDateTime) {

            this.appointmentDateTime = appointmentDateTime;
        }
    }
}