package com.hulkhiretech.payments.service.helper;

import java.util.Collections;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.hulkhiretech.payments.constant.Constant;
import com.hulkhiretech.payments.constant.ErrorCodeEnum;
import com.hulkhiretech.payments.exception.PaypalProviderException;
import com.hulkhiretech.payments.http.HttpRequest;
import com.hulkhiretech.payments.paypal.req.Amount;
import com.hulkhiretech.payments.paypal.req.ExperienceContext;
import com.hulkhiretech.payments.paypal.req.OrderRequest;
import com.hulkhiretech.payments.paypal.req.PaymentSource;
import com.hulkhiretech.payments.paypal.req.Paypal;
import com.hulkhiretech.payments.paypal.req.PurchaseUnit;
import com.hulkhiretech.payments.paypal.res.PaymentLink;
import com.hulkhiretech.payments.paypal.res.PaypalOrder;
import com.hulkhiretech.payments.paypal.res.error.PaypalErrorResponse;
import com.hulkhiretech.payments.pojo.CreateOrderReq;
import com.hulkhiretech.payments.pojo.OrderResponse;
import com.hulkhiretech.payments.util.JsonUtil;
import com.hulkhiretech.payments.util.PaypalOrderUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class CreateOrderHelper {
	
	private final JsonUtil jsonUtil;
	
	@Value("${paypal.create-order-url}")
	private String createOrderUrl;
	
	
	public HttpRequest prepareCreateOrderHttpRequest(CreateOrderReq createOrderReq, String accessToken) {
		HttpHeaders headers = prepareHeader(accessToken);

		String requestAsJson = prepareReqBodyAsJson(createOrderReq);


		//create HttpRequest
		HttpRequest httpRequest = new HttpRequest();
		httpRequest.setMethod(HttpMethod.POST);

		httpRequest.setUrl(createOrderUrl);
		httpRequest.setHeaders(headers);
		httpRequest.setBody(requestAsJson);
		return httpRequest;
	}

	private String prepareReqBodyAsJson(CreateOrderReq createOrderReq) {
		// Create Amount
		Amount amount = new Amount();
		amount.setCurrencyCode(createOrderReq.getCurrencyCode());
         //TODO commented for testing   
		
		//read the amount from createOrderReq and convert to 2 decimal places format string
		String amtStr = String.format(Constant.TWO_DECIMAL_FORMAT, createOrderReq.getAmount());

		amount.setValue(amtStr);

		// Create PurchaseUnit
		PurchaseUnit purchaseUnit = new PurchaseUnit();
		purchaseUnit.setAmount(amount);

		// Create ExperienceContext
		ExperienceContext context = new ExperienceContext();
		context.setPaymentMethodPreference(Constant.IMMEDIATE_PAYMENT_REQUIRED);
		context.setLandingPage(Constant.LANDINGPAGE_LOGIN);
		context.setShippingPreference(Constant.SHIPPING_NO_PREF_SHIPPING);
		context.setUserAction(Constant.USER_ACTION_PAY_NOW);
		context.setReturnUrl(createOrderReq.getReturnUrl());
		context.setCancelUrl(createOrderReq.getCancelUrl());

		// Create Paypal object
		Paypal paypal = new Paypal();
		paypal.setExperienceContext(context);

		// Create PaymentSource
		PaymentSource paymentSource = new PaymentSource();
		paymentSource.setPaypal(paypal);

		// Create main request object
		OrderRequest order = new OrderRequest();
		order.setIntent(Constant.INTENT_CAPTURE);
		order.setPurchaseUnits(Collections.singletonList(purchaseUnit));
		order.setPaymentSource(paymentSource);

		log.info("Created OrderRequest object: {}", order);

		// Convert Java object → JSON
		String requestAsJson = jsonUtil.toJson(order);
		return requestAsJson;
	}

	private HttpHeaders prepareHeader(String accessToken) {
		HttpHeaders headers = new HttpHeaders();
		headers.setBearerAuth(accessToken);
		headers.setContentType(MediaType.APPLICATION_JSON);

		//set header Paypal-Request-Id => UUID
		String uuid = java.util.UUID.randomUUID().toString();
		log.info("Generated UUID for Paypal-Request-Id: {}", uuid);

		headers.set(Constant.PAYPAL_REQUEST_ID, uuid);
		return headers;
	}
	
	public OrderResponse toOrderResponse(PaypalOrder paypalOrder) {
		log.info("Mapping PaypalOrder to OrderResponse: {}", paypalOrder);

		OrderResponse response = new OrderResponse();
		response.setOrderId(paypalOrder.getId());
		response.setPaypalStatus(paypalOrder.getStatus());

		String redirectLink = paypalOrder.getLinks().stream()
				.filter(link -> "payer-action".equalsIgnoreCase(link.getRel()))
				.findFirst()
				.map(PaymentLink::getHref)
				.orElse(null);

		response.setRedirectUrl(redirectLink);

		log.info("Converted PaypalOrder to OrderResponse: {}", response);

		return response;
	}
	
	public OrderResponse handlePaypalRespose(ResponseEntity<String> httpResponse) {
		log.info("Handling PayPal response in PaymentServiceImpl "
				+ "httpResponse: {}", httpResponse);

		if(httpResponse.getStatusCode().is2xxSuccessful()) { //Success case

			PaypalOrder paypalOrder = jsonUtil.fromJson(httpResponse.getBody(), PaypalOrder.class);
			log.info("Converted response to PaypalOrder: {}", paypalOrder);

			OrderResponse orderResponse  = toOrderResponse(paypalOrder);
			log.info("Converted OrderResponse: {}", orderResponse);

			//If we get a valid response with PAYER_ACTION_REQUIRED status & url & Id, then only its success else its failed 
			if(orderResponse != null 
					&& orderResponse.getOrderId() != null
					&& !orderResponse.getOrderId().isEmpty()
					&& orderResponse.getPaypalStatus() != null
					&& orderResponse.getPaypalStatus().equalsIgnoreCase(Constant.PAYER_ACTION_REQUIRED)
					&& orderResponse.getRedirectUrl() != null
					&& !orderResponse.getRedirectUrl().isEmpty()) {
				log.info("OrderResponse is valid with PAYER_ACTION_REQUIRED status");
				return orderResponse;	
			}

			log.error("Order creation failed or incomplete details received. "
					+ "OrderResponse: {}", orderResponse);


		}

		// if 4xx or 5xx then proper error handling
		if(httpResponse.getStatusCode().is4xxClientError() 
				|| httpResponse.getStatusCode().is5xxServerError()) {
			log.error("Received 4xx, 5xx error response from PayPal");

			PaypalErrorResponse PaypalErrorRes = 
					jsonUtil.fromJson(httpResponse.getBody(), PaypalErrorResponse.class);

			log.error("Paypal error response details: {}", PaypalErrorRes);

			String errorCode = ErrorCodeEnum.PAYPAL_ERROR.getErrorCode();
			String errorMessage = PaypalOrderUtil.getPaypalErrorSummary(
					PaypalErrorRes);
			log.info("Generated PayPal error summary: {}", errorMessage);


			throw new PaypalProviderException(
					errorCode,
					errorMessage,
					HttpStatus.valueOf(
							httpResponse.getStatusCode().value())); // convert integer code(eg-400) to HttpStatus code(BAD_REQUEST)	

		}

		log.error("Unexpected response from PayPal service "
				+ "httpResponse: {}", httpResponse);

		throw new PaypalProviderException(
				ErrorCodeEnum.PAYPAL_UNKNOWN_ERROR.getErrorCode(),
				ErrorCodeEnum.PAYPAL_UNKNOWN_ERROR.getErrorMessage(),
				HttpStatus.BAD_GATEWAY);

	}
	
	
}
