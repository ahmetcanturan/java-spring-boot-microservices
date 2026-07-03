package com.bank.customerservice.service;

import com.bank.customerservice.model.Customer;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * CustomerService holds our "database" of customers - except it is not
 * a real database, just a plain Java Map living in memory. This keeps
 * the module focused on learning Eureka service discovery, instead of
 * Spring Data / JPA / SQL.
 */
@Service
public class CustomerService {

    private final Map<Long, Customer> customersById;

    public CustomerService() {
        this.customersById = List.of(
                new Customer(1L, "Ava Thompson", "ava.thompson@example.com", 742),
                new Customer(2L, "Liam Carter", "liam.carter@example.com", 688)
        ).stream().collect(Collectors.toMap(Customer::customerId, customer -> customer));
    }

    public Optional<Customer> findById(Long customerId) {
        return Optional.ofNullable(customersById.get(customerId));
    }
}
