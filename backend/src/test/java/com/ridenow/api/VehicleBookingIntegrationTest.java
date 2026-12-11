package com.ridenow.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ridenow.api.entity.RoleCode;
import com.ridenow.api.entity.UserEntity;
import com.ridenow.api.repository.RoleRepository;
import com.ridenow.api.repository.UserRepository;
import com.ridenow.api.security.JwtTokenService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VehicleBookingIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenService tokenService;

    @Test
    void adminCanCreateVehicleAndCustomerBookingIsPricedIdempotentAndExclusive() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        String phoneSuffix = String.valueOf(Math.abs(System.nanoTime()) % 1_000_000_000L);
        phoneSuffix = "0".repeat(9 - phoneSuffix.length()) + phoneSuffix;
        String customerToken = registerCustomer("customer-" + suffix + "@example.test", "9" + phoneSuffix);
        String adminToken = createAdminToken("admin-" + suffix + "@example.test", "8" + phoneSuffix);
        String registrationNumber = "TEST-" + suffix.toUpperCase();

        MvcResult vehicleResult = mockMvc.perform(post("/api/v1/vehicles")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.ofEntries(
                    Map.entry("vehicleName", "Honda Test Bike"),
                    Map.entry("brand", "Honda"),
                    Map.entry("model", "Test"),
                    Map.entry("category", "BIKE"),
                    Map.entry("fuelType", "PETROL"),
                    Map.entry("registrationNumber", registrationNumber),
                    Map.entry("description", "A test vehicle"),
                    Map.entry("pricePerHour", 40),
                    Map.entry("dailyRentalCap", 799),
                    Map.entry("depositAmount", 2000),
                    Map.entry("locationBranch", "Bengaluru"),
                    Map.entry("availabilityStatus", "AVAILABLE"),
                    Map.entry("specifications", new Object[] {Map.of("name", "Engine", "value", "Test")}),
                    Map.entry("images", new Object[] {Map.of("url", "https://example.test/bike.png", "altText", "Test bike")})
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.category").value("BIKE"))
            .andExpect(jsonPath("$.fuelType").value("PETROL"))
            .andReturn();

        String vehicleId = objectMapper.readTree(vehicleResult.getResponse().getContentAsString())
            .path("vehicleId").asText();
        OffsetDateTime pickup = OffsetDateTime.now(ZoneOffset.UTC).plusDays(3).withSecond(0).withNano(0);
        OffsetDateTime returned = pickup.plusHours(2).plusMinutes(30);

        mockMvc.perform(get("/api/v1/vehicles")
                .param("location", "Bengaluru")
                .param("category", "BIKE")
                .param("fuelType", "PETROL")
                .param("search", "Test Bike"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].vehicleId").value(vehicleId));

        mockMvc.perform(get("/api/v1/bookings/quote")
                .param("vehicleId", vehicleId)
                .param("pickupLocation", "Bengaluru")
                .param("pickupDateTime", pickup.toString())
                .param("returnDateTime", returned.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rentalDuration.startedHours").value(3))
            .andExpect(jsonPath("$.hourlyAmount").value(120.0))
            .andExpect(jsonPath("$.rentalAmount").value(120.0))
            .andExpect(jsonPath("$.depositAmount").value(2000.0));

        Map<String, Object> bookingRequest = Map.of(
            "vehicleId", vehicleId,
            "pickupLocation", "Bengaluru",
            "pickupDateTime", pickup.toString(),
            "returnDateTime", returned.toString()
        );
        MvcResult createdBooking = mockMvc.perform(post("/api/v1/bookings")
                .header("Authorization", "Bearer " + customerToken)
                .header("Idempotency-Key", "booking-" + suffix)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(bookingRequest)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.bookingStatus").value("PENDING"))
            .andExpect(jsonPath("$.paymentStatus").value("PENDING"))
            .andExpect(jsonPath("$.rentalAmount").value(120.0))
            .andReturn();

        JsonNode created = objectMapper.readTree(createdBooking.getResponse().getContentAsString());
        String bookingId = created.path("bookingId").asText();
        mockMvc.perform(post("/api/v1/bookings")
                .header("Authorization", "Bearer " + customerToken)
                .header("Idempotency-Key", "booking-" + suffix)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(bookingRequest)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.bookingId").value(bookingId));

        mockMvc.perform(get("/api/v1/vehicles/availability")
                .param("vehicleId", vehicleId)
                .param("pickupLocation", "Bengaluru")
                .param("pickupDateTime", pickup.toString())
                .param("returnDateTime", returned.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.available").value(false));

        mockMvc.perform(get("/api/v1/admin/dashboard")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalBookings").value(1))
            .andExpect(jsonPath("$.totalCustomers").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
            .andExpect(jsonPath("$.totalVehicles").value(1))
            .andExpect(jsonPath("$.pendingBookings").value(1));

        mockMvc.perform(get("/api/v1/admin/customers")
                .header("Authorization", "Bearer " + adminToken)
                .param("search", "Booking Test"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].fullName").value("Booking Test Customer"));

        mockMvc.perform(get("/api/v1/admin/dashboard")
                .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/bookings/" + bookingId + "/payments/order")
                .header("Authorization", "Bearer " + customerToken)
                .header("Idempotency-Key", "rental-payment-" + suffix))
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.code").value("PAYMENT_CONFIGURATION_MISSING"));

        mockMvc.perform(post("/api/v1/bookings")
                .header("Authorization", "Bearer " + customerToken)
                .header("Idempotency-Key", "other-booking-" + suffix)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(bookingRequest)))
            .andExpect(status().isConflict());
    }

    private String registerCustomer(String email, String phoneNumber) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "fullName", "Booking Test Customer",
                    "email", email,
                    "phoneNumber", phoneNumber,
                    "password", "test-password-123"
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("accessToken").asText();
    }

    private String createAdminToken(String email, String phoneNumber) {
        var role = roleRepository.findByCode(RoleCode.ADMIN.name()).orElseThrow();
        UserEntity admin = userRepository.saveAndFlush(new UserEntity(
            "Test Admin", email, phoneNumber, passwordEncoder.encode("admin-password-123"), role
        ));
        return tokenService.issue(admin.getId(), admin.getEmail(), java.util.Set.of(RoleCode.ADMIN.name())).value();
    }
}
