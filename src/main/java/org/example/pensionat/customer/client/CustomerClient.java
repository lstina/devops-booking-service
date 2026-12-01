package org.example.pensionat.customer.client;

import org.example.pensionat.customer.model.CreateCustomerRequest;
import org.example.pensionat.customer.model.CustomerResponse;
import org.example.pensionat.customer.model.LoginRequest;
import org.example.pensionat.customer.model.UpdateCustomerRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;

@Component
public class CustomerClient {

    private final RestClient restClient;

    public CustomerClient(@Value("${customer-service.url}") String baseUrl) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(5));

        restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public CustomerResponse getCustomer(long id) {
        return readCustomer(restClient.get().uri("/api/customers/{id}", id));
    }

    public CustomerResponse createCustomer(CreateCustomerRequest request) {
        return readCustomer(restClient.post().uri("/api/customers")
                .contentType(MediaType.APPLICATION_JSON).body(request));
    }

    public CustomerResponse login(LoginRequest request) {
        return readCustomer(restClient.post().uri("/api/customers/login")
                .contentType(MediaType.APPLICATION_JSON).body(request));
    }

    public CustomerResponse updateCustomer(long id, UpdateCustomerRequest request) {
        return readCustomer(restClient.put().uri("/api/customers/{id}", id)
                .contentType(MediaType.APPLICATION_JSON).body(request));
    }

    public void deleteCustomer(long id) {
        try {
            ResponseEntity<Void> response = restClient.delete()
                    .uri("/api/customers/{id}", id)
                    .retrieve()
                    .toBodilessEntity();
            if (response.getStatusCode() != HttpStatus.NO_CONTENT) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Kundtjänsten kunde inte bekräfta raderingen");
            }
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode() == HttpStatus.CONFLICT) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Du har aktiva bokningar och kan inte radera ditt konto");
            }
            throw customerError(exception);
        } catch (RestClientException exception) {
            throw customerServiceUnavailable();
        }
    }

    private CustomerResponse readCustomer(RestClient.RequestHeadersSpec<?> request) {
        try {
            CustomerResponse customer = request.retrieve().body(CustomerResponse.class);
            if (customer == null || customer.id() <= 0) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Kundtjänsten gav inget giltigt kundsvar");
            }
            return customer;
        } catch (RestClientResponseException exception) {
            throw customerError(exception);
        } catch (RestClientException exception) {
            throw customerServiceUnavailable();
        }
    }

    private ResponseStatusException customerError(RestClientResponseException exception) {
        return switch (exception.getStatusCode().value()) {
            case 400 -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kontrollera kunduppgifterna");
            case 401 -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Kontrollera e-postadress och lösenord");
            case 404 -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Kunden finns inte");
            case 409 -> new ResponseStatusException(HttpStatus.CONFLICT, "E-postadressen är redan registrerad");
            default -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Kundtjänsten svarade inte som väntat");
        };
    }

    private ResponseStatusException customerServiceUnavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Kundtjänsten svarar inte just nu. Försök igen senare.");
    }
}
