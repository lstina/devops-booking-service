package org.example.pensionat.error;

import org.example.pensionat.booking.controller.BookingController;
import org.example.pensionat.customer.controller.CustomerController;
import org.example.pensionat.room.controller.RoomController;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;

import java.time.format.DateTimeParseException;

@ControllerAdvice(assignableTypes = {BookingController.class, CustomerController.class, RoomController.class})
public class BookingWebExceptionHandler {

    @ExceptionHandler(BadRequestException.class)
    public ModelAndView handleBadRequest(BadRequestException exception) {
        return showError(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(NotFoundException.class)
    public ModelAndView handleNotFound(NotFoundException exception) {
        return showError(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class,
            DateTimeParseException.class})
    public ModelAndView handleInvalidInput() {
        return showError(HttpStatus.BAD_REQUEST, "Kontrollera att uppgifterna är ifyllda och har rätt format");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ModelAndView handleRequestError(ResponseStatusException exception) {
        return showError(exception.getStatusCode(), exception.getReason());
    }

    private ModelAndView showError(HttpStatusCode status, String message) {
        ModelAndView view = new ModelAndView("booking-result");
        view.setStatus(status);
        view.addObject("message", message);
        return view;
    }
}
