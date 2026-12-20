
package com.example.banking.controller;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:bankingtest;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.open-in-view=false"
})
@AutoConfigureMockMvc
class CustomerControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private String uniqueEmail() {
        return "test-" + UUID.randomUUID() + "@example.com";
    }

    private String customerJson(
            String firstName,
            String lastName,
            String email,
            String phone) {

        return """
                {
                    "firstName": "%s",
                    "lastName": "%s",
                    "email": "%s",
                    "phone": "%s"
                }
                """.formatted(firstName, lastName, email, phone);
    }

    private Long extractCustomerId(MvcResult result) throws Exception {

        String response = result.getResponse().getContentAsString();

        Matcher matcher = Pattern.compile("\"id\"\\s*:\\s*(\\d+)")
                .matcher(response);

        if (!matcher.find()) {
            throw new AssertionError(
                    "Customer ID not found in response: " + response);
        }

        return Long.parseLong(matcher.group(1));
    }

    private Long createCustomer(String email) throws Exception {

        MvcResult result = mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(customerJson(
                                "Integration",
                                "Test",
                                email,
                                "9876543210")))
                .andExpect(status().isCreated())
                .andReturn();

        return extractCustomerId(result);
    }

    @Test
    void shouldCreateRetrieveUpdateAndDeleteCustomer() throws Exception {

        String email = uniqueEmail();

        // CREATE CUSTOMER
        MvcResult createResult = mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(customerJson(
                                "Rahul",
                                "Pal",
                                email,
                                "9876543210")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.firstName").value("Rahul"))
                .andExpect(jsonPath("$.lastName").value("Pal"))
                .andExpect(jsonPath("$.email").value(email))
                .andReturn();

        Long customerId = extractCustomerId(createResult);

        // RETRIEVE CUSTOMER
        mockMvc.perform(get("/api/customers/{id}", customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(customerId))
                .andExpect(jsonPath("$.email").value(email));

        // UPDATE CUSTOMER
        mockMvc.perform(put("/api/customers/{id}", customerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(customerJson(
                                "RahulUpdated",
                                "Pal",
                                email,
                                "9123456789")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("RahulUpdated"))
                .andExpect(jsonPath("$.phone").value("9123456789"));

        // VERIFY UPDATED CUSTOMER
        mockMvc.perform(get("/api/customers/{id}", customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("RahulUpdated"));

        // DELETE CUSTOMER
        mockMvc.perform(delete("/api/customers/{id}", customerId))
                .andExpect(status().isNoContent());

        // VERIFY CUSTOMER DELETION
        mockMvc.perform(get("/api/customers/{id}", customerId))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRetrieveAllCustomers() throws Exception {

        String emailOne = uniqueEmail();
        String emailTwo = uniqueEmail();

        createCustomer(emailOne);
        createCustomer(emailTwo);

        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(content().string(containsString(emailOne)))
                .andExpect(content().string(containsString(emailTwo)));
    }

    @Test
    void shouldRejectDuplicateEmail() throws Exception {

        String email = uniqueEmail();

        createCustomer(email);

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(customerJson(
                                "Duplicate",
                                "Customer",
                                email,
                                "9876543210")))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldRejectInvalidCustomerRequest() throws Exception {

        String invalidRequest = """
                {
                    "firstName": "",
                    "lastName": "Pal",
                    "email": "invalid-email",
                    "phone": "123"
                }
                """;

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnNotFoundForNonExistentCustomer() throws Exception {

        mockMvc.perform(get("/api/customers/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingNonExistentCustomer()
            throws Exception {

        mockMvc.perform(put("/api/customers/{id}", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(customerJson(
                                "Missing",
                                "Customer",
                                uniqueEmail(),
                                "9876543210")))
                .andExpect(status().isNotFound());
    }
}
