package com.hulkhiretech.payments.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.hulkhiretech.payments.constant.ErrorCodeEnum;
import com.hulkhiretech.payments.exception.PaypalProviderException;
import com.hulkhiretech.payments.pojo.CreateOrderReq;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class PaymentValidator {
	/**
	 * This method checks incoming CreateOrderReq for null values and required fields.
	 * if there in any validation error, it throws PaypalProviderException.
	 * if no error, then just runs till the end. So void return type.
	 * 
	 * @param createOrderReq the CreateOrderReq to validate
	 */
	public void validateCreateOrder(CreateOrderReq createOrderReq) {
		log.info("Validating CreateOrderReq: {}", createOrderReq);

		if (createOrderReq == null) {
			log.error("CreateOrderReq is null");
			throw new PaypalProviderException(
					ErrorCodeEnum.INVALID_REQUEST.getErrorCode(),
					ErrorCodeEnum.INVALID_REQUEST.getErrorMessage(),
					HttpStatus.BAD_REQUEST);
		}
		
		if(createOrderReq.getAmount() == null || createOrderReq.getAmount() <= 0 ) {
			log.error("Invalid amount in CreateOrderReq: {}", createOrderReq.getAmount());
			throw new PaypalProviderException(
					ErrorCodeEnum.INVALID_REQUIRED.getErrorCode(),
					ErrorCodeEnum.INVALID_REQUIRED.getErrorMessage(),
					HttpStatus.BAD_REQUEST);
		}

		if (createOrderReq.getCurrencyCode() == null || createOrderReq.getCurrencyCode().isBlank()) {
			log.error("Currency code is missing in Create Order request");
			
			throw new PaypalProviderException(
					ErrorCodeEnum.CURRENCY_CODE_REQUIRED.getErrorCode(),
					ErrorCodeEnum.CURRENCY_CODE_REQUIRED.getErrorMessage(),
					HttpStatus.BAD_REQUEST);
		}

		if (createOrderReq.getReturnUrl() == null || createOrderReq.getReturnUrl().isEmpty()) {
			log.error("Return URL is missing in Create Order request");
			
			throw new PaypalProviderException(
					ErrorCodeEnum.RETURN_URL_REQUIRED.getErrorCode(),
					ErrorCodeEnum.RETURN_URL_REQUIRED.getErrorMessage(),
					HttpStatus.BAD_REQUEST);
		}

		if (createOrderReq.getCancelUrl() == null || createOrderReq.getCancelUrl().isEmpty()) {
			log.error("Cancel URL is missing in Create Order request");
			
			throw new PaypalProviderException(
					ErrorCodeEnum.CANCEL_URL_REQUIRED.getErrorCode(),
					ErrorCodeEnum.CANCEL_URL_REQUIRED.getErrorMessage(),
					HttpStatus.BAD_REQUEST);
		}

		log.info("CreateOrderReq validation passed.");
	}
}
