package org.example.pensionat.customer.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.example.pensionat.booking.BookingStatus;
import org.example.pensionat.booking.model.Booking;
import org.example.pensionat.booking.service.BookingService;
import org.example.pensionat.customer.client.CustomerClient;
import org.example.pensionat.customer.model.CreateCustomerRequest;
import org.example.pensionat.customer.model.CustomerResponse;
import org.example.pensionat.customer.model.LoginRequest;
import org.example.pensionat.customer.model.UpdateCustomerRequest;
import org.example.pensionat.customer.service.CustomerService;
import org.example.pensionat.room.model.Room;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

import static org.example.pensionat.customer.service.CustomerService.CUSTOMER_ID_SESSION_ATTRIBUTE;

@Controller
@RequestMapping("/customers")
public class CustomerController {

    private final CustomerService customerService;
    private final CustomerClient customerClient;
    private final BookingService bookingService;

    public CustomerController(CustomerService customerService, CustomerClient customerClient,
                              BookingService bookingService) {
        this.customerService = customerService;
        this.customerClient = customerClient;
        this.bookingService = bookingService;
    }

    @GetMapping
    public String customers(@SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId,
                            Model model) {
        CustomerResponse active = customerService.getCustomerById(customerId);
        if (active == null) {
            return "redirect:/";
        }
        List<Booking> currentBookings = bookingService.getBookingByCustomerId(active.id());
        model.addAttribute(
                "bookings", currentBookings
        );
        model.addAttribute(
                "customer", active
        );
        model.addAttribute("activeStatus",
                BookingStatus.ACTIVE
        );

        return "customers";
    }

    @GetMapping("/form")
    public String showCustomerForm(

            @RequestParam Long roomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "false") boolean extraBed,

            Model model
    ) {

        bookingService.validateBookingDetails(roomId, startDate, endDate, extraBed);
        model.addAttribute("roomId", roomId);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("extraBed", extraBed);

        return "customer-form";
    }

    @PostMapping("/edit")
    public String editCustomer(@RequestParam String firstName,
                               @RequestParam String lastName,
                               @RequestParam String phoneNumber,
                               @RequestParam(defaultValue = "") String password,
                               @RequestParam(defaultValue = "") String newPassword,
                               @SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId,
                               RedirectAttributes redirect) {

        if (customerId == null) {
            return "redirect:/";
        }

        UpdateCustomerRequest request = new UpdateCustomerRequest(firstName, lastName, phoneNumber, password, newPassword);
        try {
            customerClient.updateCustomer(customerId, request);
            String message = "Profilen uppdaterad";
            if (!newPassword.isBlank()) {
                message = "Profilen uppdaterad och lösenord ändrat";
            }
            redirect.addFlashAttribute("message", message);
            redirect.addFlashAttribute("color", "success");
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() == HttpStatus.SERVICE_UNAVAILABLE) {
                throw exception;
            }
            redirect.addFlashAttribute("message", exception.getReason());
            redirect.addFlashAttribute("color", "error");
        }
        return "redirect:/customers/edit";
    }

    @GetMapping("/edit")
    public String editCustomer(@SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId,
                               Model model) {
        CustomerResponse customer = customerService.getCustomerById(customerId);
        if (customer == null) {
            return "redirect:/";
        }

        model.addAttribute("customer", customer);
        return "customer-edit";
    }

    @PostMapping
    public String createCustomer(
            @RequestParam String firstName,
            @RequestParam String lastName,
            @RequestParam String email,
            @RequestParam String phoneNumber,
            @RequestParam String password,
            HttpServletRequest servletRequest
    ) {

        CreateCustomerRequest request = new CreateCustomerRequest(
                firstName,
                lastName,
                email,
                phoneNumber,
                password
        );

        CustomerResponse customer = customerClient.createCustomer(request);
        signIn(servletRequest, customer);

        return "redirect:/customers";
    }

    @PostMapping("/booking")
    public String createCustomerWhileBooking(

            @RequestParam String firstName,
            @RequestParam String lastName,
            @RequestParam String email,
            @RequestParam String phoneNumber,
            @RequestParam String password,

            @RequestParam Long roomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam boolean extraBed,

            HttpServletRequest servletRequest,
            HttpServletResponse response,
            Model model

    ) {

        CreateCustomerRequest request = new CreateCustomerRequest(
                firstName,
                lastName,
                email,
                phoneNumber,
                password
        );

        Room room = bookingService.validateBookingDetails(roomId, startDate, endDate, extraBed);
        int totalPrice = bookingService.getTotalPrice(room, startDate, endDate, extraBed);
        model.addAttribute("roomId", roomId);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("extraBed", extraBed);

        CustomerResponse customer;
        try {
            customer = customerClient.createCustomer(request);
        } catch (ResponseStatusException exception) {
            response.setStatus(exception.getStatusCode().value());
            model.addAttribute("errorMessage", exception.getReason());
            model.addAttribute("firstName", firstName);
            model.addAttribute("lastName", lastName);
            model.addAttribute("email", email);
            model.addAttribute("phoneNumber", phoneNumber);
            return "customer-form";
        }
        signIn(servletRequest, customer);

        model.addAttribute("customer", customer);
        model.addAttribute("room", room);
        model.addAttribute("totalPrice", totalPrice);

        return "booking-form";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam String email,
            @RequestParam String password,
            HttpServletRequest servletRequest,
            HttpServletResponse response,
            Model model
    ) {
        CustomerResponse customer;
        try {
            customer = customerClient.login(new LoginRequest(email, password));
        } catch (ResponseStatusException exception) {
            response.setStatus(exception.getStatusCode().value());
            model.addAttribute("loginError", exception.getReason());
            model.addAttribute("title", "Välkommen till Hotellbokning");
            model.addAttribute("subtitle", "Sök lediga rum och boka");
            return "index";
        }
        signIn(servletRequest, customer);
        return "redirect:/customers";
    }

    @PostMapping("/delete")
    public String deleteCustomer(@SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId,
                                 HttpServletRequest request, Model model) {
        if (customerId == null) {
            return "redirect:/";
        }
        customerClient.deleteCustomer(customerId);
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        model.addAttribute("message", "Ditt konto har raderats");
        return "booking-result";
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ModelAndView showCustomerError(ResponseStatusException exception) {
        ModelAndView view = new ModelAndView("booking-result");
        view.setStatus(exception.getStatusCode());
        view.addObject("message", exception.getReason());
        return view;
    }

    @GetMapping("/logout")
    public String logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return "redirect:/";
    }

    private void signIn(HttpServletRequest request, CustomerResponse customer) {
        HttpSession session = request.getSession();
        request.changeSessionId();
        session.setAttribute(CUSTOMER_ID_SESSION_ATTRIBUTE, customer.id());
    }
}




