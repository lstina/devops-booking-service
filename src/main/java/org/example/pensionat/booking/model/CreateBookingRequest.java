package org.example.pensionat.booking.model;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record CreateBookingRequest(

        @NotNull(message = "Kund id måste anges")
        @Positive(message = "Kund-id måste vara större än noll")
        Long customerId,

        @NotNull(message = "Rum id måste anges")
        @Positive(message = "Rums-id måste vara större än noll")
        Long roomId,

        @NotNull(message = "Startdatum måste anges")
        LocalDate startDate,

        @NotNull(message = "Slutdatum måste anges")
        LocalDate endDate,

        boolean extraBed
) {
}
