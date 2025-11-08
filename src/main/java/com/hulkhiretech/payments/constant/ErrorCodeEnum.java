package com.hulkhiretech.payments.constant;

import lombok.Getter;

@Getter
public enum ErrorCodeEnum {
	
	GENERIC_ERROR("30000", "Something went wrong. Please try again later."),
    CURRENCY_CODE_REQUIRED("30001", "Currency code is a required field and cannot be null or blank"), 
    RETURN_URL_REQUIRED("30002", "Return URL is a required field and cannot be null or blank"), 
    INVALID_REQUEST("30003", "The request is invalid or malformed."),
    INVALID_REQUIRED("30004", "A required field is missing or invalid."),
    CANCEL_URL_REQUIRED("30005", "Cancel URL is a required field and cannot be null or blank"),
    PAYPAL_SERVICE_UNAVAILABLE("30006", "Paypal service is currently unavailable. Please try again later."),
	PAYPAL_ERROR("30007", "<Eroor as PayPal>"),
	PAYPAL_UNKNOWN_ERROR("30008", "An unknown error occurred with PayPal.");

    private final String errorCode;
    private final String errorMessage;

    ErrorCodeEnum(String errorCode, String errorMessage) {
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }
}
