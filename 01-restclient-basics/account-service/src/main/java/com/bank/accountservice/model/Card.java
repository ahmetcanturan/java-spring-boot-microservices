package com.bank.accountservice.model;

// This "Card" record is a LOCAL copy of the shape of the JSON that
// card-service sends back. Notice that account-service and card-service
// are two completely separate applications - they do not share Java code.
//
// account-service only needs to know "what fields will the JSON have"
// so it can convert (deserialize) the JSON response from card-service
// into a normal Java object. Jackson (Spring's JSON library) matches
// the JSON field names to these record fields automatically.
public record Card(
        String cardNumber,
        String cardType,
        String status,
        String accountId
) {
}
