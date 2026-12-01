package org.example.pensionat.booking.controller;

import jakarta.validation.Valid;
import org.example.pensionat.booking.model.Booking;
import org.example.pensionat.booking.model.ChangeBookingDatesRequest;
import org.example.pensionat.booking.model.CreateBookingRequest;
import org.example.pensionat.booking.service.BookingService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.example.pensionat.customer.service.CustomerService.CUSTOMER_ID_SESSION_ATTRIBUTE;

@RestController
@RequestMapping("/api/bookings")
public class BookingRestController {

    private final BookingService bookingService;
    public BookingRestController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Booking createBooking(@RequestBody @Valid CreateBookingRequest request,
                                 @SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId) {
        if (customerId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Du måste logga in");
        }
        if (!customerId.equals(request.customerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Du kan bara boka åt dig själv");
        }
        return bookingService.createBooking(request);
    }

    @GetMapping
    public List<Booking> getCustomerBookings(
            @SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId) {
        if (customerId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Du måste logga in");
        }
        return bookingService.getBookingByCustomerId(customerId);
    }

    @GetMapping("/customers/{customerId}/active")
    public boolean hasActiveBookings(@PathVariable long customerId) {
        if (customerId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kund-id måste vara större än noll");
        }
        return bookingService.hasActiveBookings(customerId);
    }

    @PatchMapping("/{id}/cancel")
    public Booking cancelBooking(@PathVariable Long id,
                                 @SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId) {
        return bookingService.cancelBooking(id, customerId);
    }

    @PatchMapping("/{id}/changedate")
    public Booking changedateBooking(@RequestBody @Valid ChangeBookingDatesRequest request, @PathVariable Long id,
                                     @SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId) {
        return bookingService.changeBookingDate(id, customerId, request.startDate(), request.endDate());
    }
}
