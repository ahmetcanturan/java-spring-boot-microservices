package com.bank.customerservice.model;

/**
 * Customer is our simple in-memory data model. There is no database in
 * this module - we keep a small hardcoded list of customers in
 * CustomerService, just so we have something real to return from the
 * REST endpoints.
 *
 * This is a Java "record": a compact way to write a class that only
 * holds data. Java automatically generates the constructor, getters
 * (like customerId() instead of getCustomerId()), equals(), hashCode()
 * and toString() for us.
 */
public record Customer(
        Long customerId,
        String fullName,
        String email,
        int creditScore
) {
}
