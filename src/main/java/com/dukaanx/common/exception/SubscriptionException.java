package com.dukaanx.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.PAYMENT_REQUIRED)
public class SubscriptionException extends RuntimeException {

    private final String errorCode;

    public SubscriptionException(String message) {
        super(message);
        this.errorCode = "SUBSCRIPTION_EXPIRED";
    }

    public SubscriptionException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
