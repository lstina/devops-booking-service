package org.example.pensionat.ui.controller;

import org.example.pensionat.customer.service.CustomerService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.SessionAttribute;

import static org.example.pensionat.customer.service.CustomerService.CUSTOMER_ID_SESSION_ATTRIBUTE;

@Controller
public class
HomeController {

    private final CustomerService customerService;

    public HomeController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping("/")
    public String home(@SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId,
                       Model model) {
        model.addAttribute(
                "title",
                "Välkommen till Hotellbokning"
        );
        model.addAttribute(
                "subtitle",
                "Sök lediga rum och boka"
        );

        model.addAttribute(
                "activeCustomer",
                customerService.getCustomerForPublicPage(customerId)
        );

        return "index";
    }
}
