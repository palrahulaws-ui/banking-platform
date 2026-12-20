
package com.example.banking.dto;

public record CustomerResponse(
    Long id,
    String firstName,
    String lastName,
    String email,
    String phone
) {}
