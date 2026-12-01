package org.example.pensionat.customer.service;

import org.example.pensionat.customer.client.CustomerClient;
import org.example.pensionat.customer.model.CustomerResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CustomerService {

    public static final String CUSTOMER_ID_SESSION_ATTRIBUTE = "customerServiceId";

    private final CustomerClient customerClient;

    public CustomerService(CustomerClient customerClient) {
        this.customerClient = customerClient;
    }

    public CustomerResponse getCustomerById(Long customerId) {
        if (customerId == null) {
            return null;
        }
        try {
            return customerClient.getCustomer(customerId);
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() == HttpStatus.NOT_FOUND) {
                return null;
            }
            throw exception;
        }
    }

    public CustomerResponse getCustomerForPublicPage(Long customerId) {
        try {
            return getCustomerById(customerId);
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() == HttpStatus.SERVICE_UNAVAILABLE) {
                // Startsidan och rumssökningen ska fungera även när kundtjänsten är nere.
                return null;
            }
            throw exception;
        }
    }
}
