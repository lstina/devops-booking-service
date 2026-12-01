package org.example.pensionat.customer.model;

public record UpdateCustomerRequest(
        String firstName,
        String lastName,
        String phoneNumber,
        String currentPassword,
        String newPassword
) {
}
