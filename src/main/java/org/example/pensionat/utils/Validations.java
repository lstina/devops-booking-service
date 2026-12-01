package org.example.pensionat.utils;
import org.example.pensionat.error.BadRequestException;
import java.time.LocalDate;

public class Validations {

    public static void validateDateRange(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            throw new BadRequestException("Startdatum och slutdatum måste anges");
        }
        if (end.isBefore(start)) {
            throw new BadRequestException("Slutdatum måste vara efter startdatum");
        }
    }

    public static void validateBookingDates(LocalDate start, LocalDate end) {
        validateDateRange(start, end);
        if (start.isBefore(LocalDate.now())) {
            throw new BadRequestException("Startdatum kan inte vara bakåt i tiden");
        }
    }
}
