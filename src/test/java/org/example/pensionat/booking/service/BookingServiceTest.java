package org.example.pensionat.booking.service;

import org.example.pensionat.booking.BookingStatus;
import org.example.pensionat.booking.model.Booking;
import org.example.pensionat.booking.model.CreateBookingRequest;
import org.example.pensionat.booking.repository.BookingRepository;
import org.example.pensionat.customer.client.CustomerClient;
import org.example.pensionat.customer.model.CustomerResponse;
import org.example.pensionat.room.RoomType;
import org.example.pensionat.room.model.Room;
import org.example.pensionat.room.repository.RoomRepository;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private CustomerClient customerClient;

    @InjectMocks
    private BookingService bookingService;
    private Room room1 = new Room();
    private Booking booking1 = new Booking();
    private Booking booking2 = new Booking();
    private Booking booking3 = new Booking();
    private List<Booking> bookingList = new ArrayList<>();

    @BeforeEach
    void setUp() {
        room1 = new Room();
        booking1 = new Booking(
                1L,
                room1,
                LocalDate.now(),
                LocalDate.now().plusDays(4),
                false,
                BookingStatus.ACTIVE
        );
        booking2 = new Booking(
                1L,
                room1,
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(6),
                true,
                BookingStatus.CANCELLED
        );

        booking3 = new Booking(
                1L,
                room1,
                LocalDate.now().minusDays(10),
                LocalDate.now().minusDays(1),
                false,
                BookingStatus.ACTIVE
        );
        bookingList = List.of(booking1, booking2, booking3);
    }

    @Test
    void shouldCancelExpiredBookings() {

        List<Booking> bookings = List.of(booking3);

        //Mockito override, när. findAll anropas returnerar vi våran egna mock lista
        when(bookingRepository.findAll()).thenReturn(bookings);

        bookingService.updateExpiredBookings();

        assertEquals(BookingStatus.CANCELLED, booking3.getStatus());

        verify(bookingRepository).saveAll(bookings);
    }

    @Test
    void getBookingsForCustomer() {

        long customerId = 1L;
        when(bookingRepository.findByCustomerId(customerId)).thenReturn(bookingList);
        List<Booking> results = bookingService.getBookingByCustomerId(customerId);
        assertNotNull(results);
        assertEquals(3, results.size());
        assertThat(results, Matchers.contains(booking1, booking2, booking3));

        verify(bookingRepository).findByCustomerId(customerId);
    }

    @Test
    void savesBookingAfterCheckingCustomer() {
        CreateBookingRequest request = validBookingRequest();
        when(customerClient.getCustomer(request.customerId()))
                .thenReturn(new CustomerResponse(1L, "Test", "Kund", "kund@example.test", "0700000000"));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(call -> call.getArgument(0));

        Booking booking = bookingService.createBooking(request);

        assertEquals(1L, booking.getCustomerId());
        InOrder order = inOrder(customerClient, bookingRepository);
        order.verify(customerClient).getCustomer(request.customerId());
        order.verify(bookingRepository).save(booking);
    }

    @Test
    void doesNotSaveBookingWhenCustomerIsMissing() {
        CreateBookingRequest request = validBookingRequest();
        when(customerClient.getCustomer(request.customerId()))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> bookingService.createBooking(request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void doesNotSaveBookingWhenCustomerServiceIsUnavailable() {
        CreateBookingRequest request = validBookingRequest();
        when(customerClient.getCustomer(request.customerId()))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> bookingService.createBooking(request));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    private CreateBookingRequest validBookingRequest() {
        Room room = new Room(RoomType.SINGLE, "101", "Test", 500);
        room.setId(2L);
        when(roomRepository.findById(room.getId())).thenReturn(Optional.of(room));
        return new CreateBookingRequest(1L, room.getId(), LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(3), false);
    }

}
