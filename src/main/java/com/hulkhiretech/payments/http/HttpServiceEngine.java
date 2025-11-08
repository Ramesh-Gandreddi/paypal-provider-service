package com.hulkhiretech.payments.http;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import com.hulkhiretech.payments.constant.ErrorCodeEnum;
import com.hulkhiretech.payments.exception.PaypalProviderException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
@RequiredArgsConstructor
public class HttpServiceEngine {

	private final RestClient restClient;

	public ResponseEntity<String> makeHttpCall(HttpRequest httpRequest) {
		log.info("Making HTTP call in HttpServiceEngine");


		try {
			ResponseEntity<String> httpResponse =	restClient.method(httpRequest.getMethod())
					.uri(httpRequest.getUrl())
					.headers(restClientHeaders->restClientHeaders.addAll(httpRequest.getHeaders()))
					.body(httpRequest.getBody())
					.retrieve()
					.toEntity(String.class);

			log.info("HTTP call completed httpResponse: {}", httpResponse);

			return httpResponse;
		} catch (HttpClientErrorException | HttpServerErrorException e) {
			// valid error response from server
			log.error("HTTP error response received: {}", e.getMessage(),e);
			
			//if the eroor is gatway time out or service unavailable, throw PaypalProviderException
			if (e.getStatusCode() == HttpStatus.GATEWAY_TIMEOUT ||
					e.getStatusCode() == HttpStatus.SERVICE_UNAVAILABLE) {
				log.error("PayPal service is unavailable or timed out");
				throw new PaypalProviderException(
						ErrorCodeEnum.PAYPAL_SERVICE_UNAVAILABLE.getErrorCode(),
						ErrorCodeEnum.PAYPAL_SERVICE_UNAVAILABLE.getErrorMessage(),
						HttpStatus.SERVICE_UNAVAILABLE);
			}
			
			// return ResponseEntity with error deatails
			String errorResponse = e.getResponseBodyAsString();
			return ResponseEntity.status(e.getStatusCode())
					.body(errorResponse);
			
		} catch (Exception e) { // No Response Case

			log.error("Error during HTTP call: {}", e.getMessage());
			
			throw new PaypalProviderException(
					ErrorCodeEnum.PAYPAL_SERVICE_UNAVAILABLE.getErrorCode(),
					ErrorCodeEnum.PAYPAL_SERVICE_UNAVAILABLE.getErrorMessage(),
					HttpStatus.SERVICE_UNAVAILABLE);
		}



	}
}
