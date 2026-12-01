package org.example.pensionat.room.controller;

import org.example.pensionat.customer.service.CustomerService;
import org.example.pensionat.room.model.Room;
import org.example.pensionat.room.service.RoomService;
import org.example.pensionat.utils.Validations;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;

import org.example.pensionat.room.RoomType;
import org.springframework.ui.Model;

import java.util.List;
import java.time.LocalDate;

import static org.example.pensionat.customer.service.CustomerService.CUSTOMER_ID_SESSION_ATTRIBUTE;

@Controller
@RequestMapping("/rooms")
public class RoomController {

    private final RoomService roomService;
    private final CustomerService customerService;

    public RoomController(RoomService roomService, CustomerService customerService) {

        this.roomService = roomService;
        this.customerService = customerService;

    }

    @GetMapping
    public String rooms(@SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId,
                        Model model) {
        model.addAttribute("rooms", roomService.getAllRooms());
        model.addAttribute("activeCustomer", customerService.getCustomerForPublicPage(customerId));
        return "rooms";
    }

    @GetMapping("/search")
    public String searchRooms(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam RoomType roomType,
            @SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId,
            Model model) {

        Validations.validateBookingDates(startDate, endDate);
        List<Room> availableRooms = roomService.getAvailableRooms(roomType, startDate, endDate);

        model.addAttribute("activeCustomer", customerService.getCustomerForPublicPage(customerId));
        model.addAttribute("rooms", availableRooms);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);

        return "rooms";
    }
}

