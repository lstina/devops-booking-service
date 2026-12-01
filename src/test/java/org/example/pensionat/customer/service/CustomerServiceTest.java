package org.example.pensionat.customer.service;

import org.example.pensionat.customer.client.CustomerClient;
import org.example.pensionat.customer.model.CustomerResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerClient customerClient;

    @InjectMocks
    private CustomerService customerService;

    @Test
    void returnsCustomerFromCustomerService() {
        CustomerResponse customer = new CustomerResponse(1L, "Test", "Kund", "kund@example.test", "0700000000");
        when(customerClient.getCustomer(1L)).thenReturn(customer);

        assertSame(customer, customerService.getCustomerById(1L));
    }

    @Test
    void doesNotLookUpCustomerForGuest() {
        assertNull(customerService.getCustomerById(null));

        verifyNoInteractions(customerClient);
    }

    @Test
    void returnsNullWhenCustomerNoLongerExists() {
        when(customerClient.getCustomer(1L)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        assertNull(customerService.getCustomerById(1L));
    }

    @Test
    void publicPageCanBeShownWhenCustomerServiceIsUnavailable() {
        when(customerClient.getCustomer(1L)).thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));

        assertNull(customerService.getCustomerForPublicPage(1L));
    }
}
