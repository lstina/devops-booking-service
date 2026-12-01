package org.example.pensionat.booking.model;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record ChangeBookingDatesRequest(
        @NotNull(message = "Startdatum måste anges") LocalDate startDate,
        @NotNull(message = "Slutdatum måste anges") LocalDate endDate
) {
}
