package com.bank.accountservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

// -----------------------------------------------------------------------
// THIS is the class that actually holds the values that came FROM the
// Config Server, instead of from this service's own application.yml.
//
// @Value("${bank.interest-rate}") and @Value("${bank.feature....}") work
// exactly like they would with a local property, but the ACTUAL VALUE
// is coming over HTTP from config-server (see account-service.yml and
// account-service-dev.yml in the config-server module). Spring does not
// care where a property came from - local file, environment variable,
// or a remote Config Server - it is all merged into one "Environment".
//
// WHY @RefreshScope?
// By default, Spring reads @Value fields ONCE, when the bean is created
// at startup, and never again. If you edited the config file and asked
// config-server for the new value, this bean would still be holding the
// OLD value forever, unless you restarted the whole app.
//
// @RefreshScope changes that: it wraps this bean in a special proxy that
// Spring Cloud can throw away and recreate on demand. When someone calls
// the actuator endpoint POST /actuator/refresh, Spring Cloud:
//   1. asks config-server for the latest config again
//   2. destroys the old @RefreshScope bean instance(s)
//   3. creates fresh instance(s), re-reading @Value from the new config
//
// The result: the values below can change WITHOUT restarting this whole
// Spring Boot application. That is the key "aha" moment of this module -
// see README.md for the exact steps to try this yourself.
// -----------------------------------------------------------------------
@Component
@RefreshScope
public class BankConfigProperties {

    @Value("${bank.interest-rate}")
    private double interestRate;

    @Value("${bank.feature.new-dashboard-enabled}")
    private boolean newDashboardEnabled;

    public double getInterestRate() {
        return interestRate;
    }

    public boolean isNewDashboardEnabled() {
        return newDashboardEnabled;
    }
}
