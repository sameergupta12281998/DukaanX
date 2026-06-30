package com.dukaanx.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class OtpException extends RuntimeException {

    private final String errorCode;

    public OtpException(String message) {
        super(message);
        this.errorCode = "OTP_ERROR";
    }

    public OtpException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
