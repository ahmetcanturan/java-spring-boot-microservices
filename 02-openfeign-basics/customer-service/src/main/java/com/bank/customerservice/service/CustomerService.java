package com.bank.customerservice.service;

import com.bank.customerservice.model.Customer;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * CustomerService holds our "database" - except it is not a real
 * database, just a plain Java Map living in memory. This keeps the
 * module focused on learning OpenFeign, instead of learning Spring
 * Data / JPA / SQL.
 *
 * Every time the app restarts, this data resets to the same three
 * customers.
 */
@Service
public class CustomerService {

    private final Map<Long, Customer> customersById;

    public CustomerService() {
        // customerId 1 and 2 match customerId values used in loan-service's
        // hardcoded loan data, so calling the loan-summary endpoint for
        // those customers returns a non-empty list of loans.
        this.customersById = List.of(
                new Customer(1L, "Ayşe Yılmaz", "ayse.yilmaz@example.com", 742),
                new Customer(2L, "Mehmet Demir", "mehmet.demir@example.com", 688),
                new Customer(3L, "Elif Kaya", "elif.kaya@example.com", 801)
        ).stream().collect(Collectors.toMap(Customer::customerId, customer -> customer));
    }

    /**
     * Returns the customer with the given id, or an empty Optional if
     * no such customer exists. Using Optional here forces the caller
     * (the controller) to explicitly deal with the "not found" case,
     * instead of accidentally working with a null value.
     */
    public Optional<Customer> findById(Long customerId) {
        return Optional.ofNullable(customersById.get(customerId));
    }
}
