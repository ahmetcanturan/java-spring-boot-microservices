package com.bank.accountservice.client;

import com.bank.accountservice.model.Card;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;

// This class is responsible for ONE thing: calling card-service over HTTP.
// Keeping this logic in its own small class (instead of inside the
// controller) makes the code easier to read and easier to test.
@Component
public class CardServiceClient {

    private static final Logger log = LoggerFactory.getLogger(CardServiceClient.class);

    private final RestClient cardServiceRestClient;

    // Spring automatically gives us the RestClient bean we defined in
    // RestClientConfig. This is called "dependency injection" - we don't
    // create the RestClient ourselves, Spring hands it to us.
    public CardServiceClient(RestClient cardServiceRestClient) {
        this.cardServiceRestClient = cardServiceRestClient;
    }

    // Calls: GET http://localhost:8082/api/cards/account/{accountId}
    // and returns the list of cards for that account.
    //
    // Why can this call fail? A few real-world reasons:
    //   - card-service might be DOWN (not started, crashed, restarting).
    //   - There could be a network problem between the two services.
    //   - card-service might return an error status (like 404 or 500).
    //
    // In THIS module we only do simple, basic error handling: if
    // something goes wrong, we catch the exception, log a message, and
    // return an empty list so account-service can still respond instead
    // of crashing.
    //
    // NOTE: We are NOT adding retries, timeouts, or circuit breakers here.
    // That is intentional! Those topics come later in module 03
    // (timeout-retry-circuitbreaker), where you'll learn the PROPER way
    // to make these calls resilient.
    public List<Card> getCardsForAccount(String accountId) {
        try {
            // .get()               -> we want to do an HTTP GET request
            // .uri(...)            -> the path to call, appended to the baseUrl
            // .retrieve()          -> actually send the request and start
            //                         reading the response
            // .body(Card[].class)  -> convert ("deserialize") the JSON response
            //                         body straight into a Card[] array for us
            Card[] cards = cardServiceRestClient
                    .get()
                    .uri("/api/cards/account/{accountId}", accountId)
                    .retrieve()
                    .body(Card[].class);

            return cards == null ? List.of() : List.of(cards);

        } catch (RestClientResponseException e) {
            // This exception means card-service DID respond, but with an
            // error HTTP status code, like 404 Not Found or 500 Internal
            // Server Error. e.getStatusCode() tells us exactly which one.
            log.warn("card-service returned an error status {} for accountId={}",
                    e.getStatusCode(), accountId);
            return List.of();

        } catch (RestClientException e) {
            // This is the more general exception. It usually means the
            // request never even got a response - for example, card-service
            // is not running at all, or there's a network/connection problem.
            log.warn("Could not reach card-service for accountId={}: {}",
                    accountId, e.getMessage());
            return List.of();
        }
    }
}
