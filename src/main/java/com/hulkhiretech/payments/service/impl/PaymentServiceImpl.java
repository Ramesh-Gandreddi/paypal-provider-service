package com.hulkhiretech.payments.service.impl;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.hulkhiretech.payments.constant.Constant;
import com.hulkhiretech.payments.constant.ErrorCodeEnum;
import com.hulkhiretech.payments.exception.PaypalProviderException;
import com.hulkhiretech.payments.http.HttpRequest;
import com.hulkhiretech.payments.http.HttpServiceEngine;
import com.hulkhiretech.payments.paypal.res.PaypalOrder;
import com.hulkhiretech.payments.paypal.res.error.PaypalErrorResponse;
import com.hulkhiretech.payments.pojo.CreateOrderReq;
import com.hulkhiretech.payments.pojo.OrderResponse;
import com.hulkhiretech.payments.service.PaymentValidator;
import com.hulkhiretech.payments.service.TokenService;
import com.hulkhiretech.payments.service.helper.CreateOrderHelper;
import com.hulkhiretech.payments.service.interfaces.PaymentService;
import com.hulkhiretech.payments.util.JsonUtil;
import com.hulkhiretech.payments.util.PaypalOrderUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {


	private final TokenService tokenService;
	private final HttpServiceEngine httpServiceEngine;
	private final JsonUtil jsonUtil;
	private final CreateOrderHelper createOrderHelper;

	private final PaymentValidator paymentValidator;

	@Override
	public OrderResponse createOrder(CreateOrderReq createOrderReq) {
		log.info("createOrder method called in PaymentServiceImpl || createOrderReq: {}",
				createOrderReq);

		paymentValidator.validateCreateOrder(createOrderReq);

		log.info("create order request validated successfully");


		String accessToken = tokenService.getAccessToken();
		log.info("Access token retrieved: {}", accessToken);


		HttpRequest httpRequest = createOrderHelper.prepareCreateOrderHttpRequest(createOrderReq, accessToken);

		log.info("Prepared HttpRequest for OAuth: {}", httpRequest);

		ResponseEntity<String> httpResponse = httpServiceEngine.makeHttpCall(httpRequest);
		log.info("HTTP Response from HttpServiceEngine: {}", httpResponse);

		// use modelmapper to convert response body to PaypalOrder object

		OrderResponse orderResponse = createOrderHelper.handlePaypalRespose(httpResponse);
		log.info("Final OrderResponse to be returned: {}", orderResponse);

		return orderResponse;
	}



}
