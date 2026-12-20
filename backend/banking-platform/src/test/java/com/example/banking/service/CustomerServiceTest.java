
package com.example.banking.service;

import com.example.banking.dto.CustomerRequest;
import com.example.banking.dto.CustomerResponse;
import com.example.banking.entity.Customer;
import com.example.banking.repository.CustomerRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerService customerService;

    private Customer customer;
    private CustomerRequest request;

    @BeforeEach
    void setUp() {
        customer = new Customer(
                "Rahul",
                "Pal",
                "rahul@example.com",
                "9876543210"
        );

        request = new CustomerRequest(
                "Rahul",
                "Pal",
                "rahul@example.com",
                "9876543210"
        );
    }

    @Test
    void getAllCustomers_ShouldReturnCustomerList() {

        when(customerRepository.findAll())
                .thenReturn(List.of(customer));

        List<CustomerResponse> result =
                customerService.getAllCustomers();

        assertEquals(1, result.size());
        assertEquals("Rahul", result.get(0).firstName());
        assertEquals("rahul@example.com", result.get(0).email());

        verify(customerRepository).findAll();
    }

    @Test
    void getAllCustomers_ShouldReturnEmptyList() {

        when(customerRepository.findAll())
                .thenReturn(List.of());

        List<CustomerResponse> result =
                customerService.getAllCustomers();

        assertTrue(result.isEmpty());

        verify(customerRepository).findAll();
    }

    @Test
    void getCustomerById_ShouldReturnCustomer() {

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        CustomerResponse result =
                customerService.getCustomerById(1L);

        assertEquals("Rahul", result.firstName());
        assertEquals("Pal", result.lastName());
        assertEquals("rahul@example.com", result.email());
    }

    @Test
    void getCustomerById_ShouldThrowNotFound() {

        when(customerRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> customerService.getCustomerById(99L)
                );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void createCustomer_ShouldSaveCustomer() {

        when(customerRepository.existsByEmailIgnoreCase(
                "rahul@example.com"))
                .thenReturn(false);

        when(customerRepository.save(any(Customer.class)))
                .thenReturn(customer);

        CustomerResponse result =
                customerService.createCustomer(request);

        assertEquals("Rahul", result.firstName());
        assertEquals("rahul@example.com", result.email());

        verify(customerRepository).save(any(Customer.class));
    }

    @Test
    void createCustomer_ShouldThrowConflictForDuplicateEmail() {

        when(customerRepository.existsByEmailIgnoreCase(
                "rahul@example.com"))
                .thenReturn(true);

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> customerService.createCustomer(request)
                );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(customerRepository, never()).save(any(Customer.class));
    }

    @Test
    void updateCustomer_ShouldUpdateExistingCustomer() {

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(customerRepository.existsByEmailIgnoreCase(
                "rahul.updated@example.com"))
                .thenReturn(false);

        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerRequest updatedRequest =
                new CustomerRequest(
                        "Rahul Updated",
                        "Pal",
                        "rahul.updated@example.com",
                        "9876543211"
                );

        CustomerResponse result =
                customerService.updateCustomer(1L, updatedRequest);

        assertEquals("Rahul Updated", result.firstName());
        assertEquals("Pal", result.lastName());
        assertEquals("rahul.updated@example.com", result.email());
        assertEquals("9876543211", result.phone());

        verify(customerRepository).existsByEmailIgnoreCase(
                "rahul.updated@example.com");

        verify(customerRepository).save(customer);
    }

    @Test
    void updateCustomer_ShouldAllowExistingEmail() {

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerRequest sameEmailRequest =
                new CustomerRequest(
                        "Rahul",
                        "Pal Updated",
                        "RAHUL@example.com",
                        "9876543210"
                );

        CustomerResponse result =
                customerService.updateCustomer(1L, sameEmailRequest);

        assertEquals("Pal Updated", result.lastName());

        verify(customerRepository, never())
                .existsByEmailIgnoreCase(anyString());
    }

    @Test
    void updateCustomer_ShouldThrowConflictForDuplicateEmail() {

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(customerRepository.existsByEmailIgnoreCase(
                "other@example.com"))
                .thenReturn(true);

        CustomerRequest duplicateRequest =
                new CustomerRequest(
                        "Rahul",
                        "Pal",
                        "other@example.com",
                        "9876543210"
                );

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> customerService.updateCustomer(
                                1L, duplicateRequest)
                );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(customerRepository, never()).save(any(Customer.class));
    }

    @Test
    void deleteCustomer_ShouldDeleteExistingCustomer() {

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        customerService.deleteCustomer(1L);

        verify(customerRepository).delete(customer);
    }

    @Test
    void deleteCustomer_ShouldThrowNotFound() {

        when(customerRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> customerService.deleteCustomer(99L)
        );

        verify(customerRepository, never()).delete(any(Customer.class));
    }
}
