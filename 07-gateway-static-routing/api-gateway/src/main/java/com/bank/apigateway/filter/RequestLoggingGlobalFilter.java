package com.bank.apigateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;

// WHAT IS A "FILTER" IN AN API GATEWAY?
// ----------------------------------------------------------------------
// A filter is a small piece of code that runs WHILE a request is passing
// through the gateway, and can look at (or even change) the request
// and/or the response. Filters are how a gateway does anything beyond
// "just forward the request" - for example:
//   - Adding/removing HTTP headers (see AddResponseHeader / AddRequestHeader
//     configured in application.yml on our two routes).
//   - Logging what is happening (this class!).
//   - Later (module 08): checking an auth token before letting the
//     request continue, or rejecting a request if it's coming in too fast
//     (rate limiting).
//
// There are two kinds of filters in Spring Cloud Gateway:
//   1. Route-specific filters - configured in YAML per route (like the
//      AddResponseHeader / AddRequestHeader lines in application.yml).
//      They only apply to requests matching that one route.
//   2. GLOBAL filters (this class!) - a Java class implementing
//      GlobalFilter. Spring Cloud Gateway automatically applies a
//      GlobalFilter to EVERY route, for EVERY request that comes through
//      the gateway, no YAML wiring needed. This is exactly what makes a
//      gateway a true "single entry point": one piece of code sees
//      100% of the traffic flowing into our whole system.
//
// THIS FILTER: for every single request that comes through the gateway,
// it logs the path the client asked for, and the actual backend URI the
// gateway decided to forward it to. Run the gateway, make a few curl
// calls through it, and watch this show up in the gateway's console -
// that is the "one entry point sees everything" lesson made concrete.
@Component
public class RequestLoggingGlobalFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingGlobalFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();

        // "chain.filter(exchange)" hands the request off to the rest of
        // the filter chain (route matching, other filters, and finally
        // the actual proxy call to the backend service). We attach
        // ".then(...)" so our logging code runs AFTER routing has been
        // decided, which is the point where Spring Cloud Gateway has
        // figured out the downstream URI and stored it as an exchange
        // attribute.
        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            URI routedToUri = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR);

            if (routedToUri != null) {
                log.info("Gateway received request for {}, forwarding to {}", path, routedToUri);
            } else {
                // This happens if no route matched the request at all
                // (e.g. a typo'd path) - useful to see while learning!
                log.info("Gateway received request for {}, but NO route matched it", path);
            }
        }));
    }

    // Ordered.HIGHEST_PRECEDENCE means "run this filter as early as
    // possible, before other global filters." For a simple logging
    // filter like this one, exact ordering doesn't matter much, but it's
    // good practice to be explicit about it - later, in module 08, order
    // will matter a lot more (e.g. authentication must run before rate
    // limiting, or vice versa, depending on the design).
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
