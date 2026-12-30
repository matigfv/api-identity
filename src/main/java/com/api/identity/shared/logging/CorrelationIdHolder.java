package com.api.identity.shared.logging;

import org.slf4j.MDC;

public final class CorrelationIdHolder {

    private CorrelationIdHolder() {
    }

    public static String current() {
        return MDC.get(CorrelationIdFilter.MDC_KEY);
    }
}
