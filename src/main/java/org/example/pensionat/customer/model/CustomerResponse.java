package org.example.pensionat.customer.model;

public record CustomerResponse(long id, String firstName, String lastName, String email, String phoneNumber) {
}
