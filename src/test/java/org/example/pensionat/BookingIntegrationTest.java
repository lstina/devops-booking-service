package org.example.pensionat;

import org.example.pensionat.booking.model.Booking;
import org.example.pensionat.booking.repository.BookingRepository;
import org.example.pensionat.customer.client.CustomerClient;
import org.example.pensionat.customer.model.CustomerResponse;
import org.example.pensionat.customer.model.LoginRequest;
import org.example.pensionat.room.RoomType;
import org.example.pensionat.room.model.Room;
import org.example.pensionat.room.repository.RoomRepository;
import org.example.pensionat.seeder.DataSeeder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.jpa.hibernate.ddl-auto=update", "server.address=127.0.0.1"})
@Import(PensionatApplicationTests.TestDatabaseConfiguration.class)
class BookingIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @MockitoBean
    private CustomerClient customerClient;

    // Testet skapar egna rum och ska lämna äldre bokningar orörda vid uppstart.
    @MockitoBean(enforceOverride = true)
    private DataSeeder dataSeeder;

    @MockitoBean(name = "updateBoookings", enforceOverride = true)
    private CommandLineRunner updateBookings;

    private Room room;
    private long customerId;
    private LocalDate startDate;
    private LocalDate endDate;
    private HttpClient client;

    @BeforeEach
    void setUp() throws Exception {
        checkTestDatabase();
        room = roomRepository.save(new Room(RoomType.SINGLE, "IT-" + UUID.randomUUID(), "Testrum", 500));
        customerId = Long.MAX_VALUE - room.getId();
        startDate = LocalDate.now().plusDays(2);
        endDate = startDate.plusDays(2);

        String email = "integration@example.test";
        String password = "Testlogin123";
        CustomerResponse customer = new CustomerResponse(customerId, "Test", "Kund", email, "0700000000");
        when(customerClient.login(new LoginRequest(email, password))).thenReturn(customer);

        CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        client = HttpClient.newBuilder().cookieHandler(cookies).build();
        HttpResponse<String> login = post("/customers/login", "application/x-www-form-urlencoded",
                "email=integration%40example.test&password=" + password);
        assertEquals(302, login.statusCode());
        assertTrue(cookies.getCookieStore().getCookies().stream()
                .anyMatch(cookie -> cookie.getName().equals("JSESSIONID")));
    }

    @AfterEach
    void cleanUp() {
        if (room != null) {
            checkTestDatabase();
            bookingRepository.deleteAll(testBookings());
            roomRepository.deleteById(room.getId());
        }
        if (client != null) {
            client.close();
        }
    }

    @Test
    void createBookingTest() throws Exception {
        customerExists();

        HttpResponse<String> response = createBooking(startDate, endDate);
        assertEquals(201, response.statusCode(), response::body);

        List<Booking> bookings = testBookings();
        assertEquals(1, bookings.size());
        Booking saved = bookings.getFirst();
        assertEquals(customerId, saved.getCustomerId());
        assertEquals(room.getId(), saved.getRoom().getId());
        assertEquals(startDate, saved.getStartDate());
        assertEquals(endDate, saved.getEndDate());
    }

    @Test
    void doubleBookingTest() throws Exception {
        customerExists();
        HttpResponse<String> first = createBooking(startDate, endDate);
        assertEquals(201, first.statusCode(), first::body);
        List<Booking> before = testBookings();
        assertEquals(1, before.size());

        HttpResponse<String> second = createBooking(startDate, endDate);
        assertEquals(409, second.statusCode(), second::body);

        List<Booking> after = testBookings();
        assertEquals(1, after.size());
        assertEquals(before.getFirst().getId(), after.getFirst().getId());
    }

    @Test
    void invalidDatesTest() throws Exception {
        HttpResponse<String> response = createBooking(endDate, startDate);
        assertEquals(400, response.statusCode(), response::body);
        assertTrue(response.body().contains("Slutdatum måste vara efter startdatum"), response::body);

        assertTrue(testBookings().isEmpty());
    }

    private void checkTestDatabase() {
        assertEquals("backend2_booking_test", jdbcTemplate.queryForObject("SELECT DATABASE()", String.class));
    }

    private List<Booking> testBookings() {
        return bookingRepository.findByCustomerId(customerId).stream()
                .filter(booking -> room.getId().equals(booking.getRoom().getId()))
                .toList();
    }

    private void customerExists() {
        when(customerClient.getCustomer(customerId))
                .thenReturn(new CustomerResponse(customerId, "Test", "Kund", "integration@example.test", "0700000000"));
    }

    private HttpResponse<String> createBooking(LocalDate start, LocalDate end) throws Exception {
        String body = """
                {"customerId": %d, "roomId": %d, "startDate": "%s", "endDate": "%s", "extraBed": false}
                """.formatted(customerId, room.getId(), start, end);
        return post("/api/bookings", "application/json", body);
    }

    private HttpResponse<String> post(String path, String contentType, String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Content-Type", contentType)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
