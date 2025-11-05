package com.hulkhiretech.payments.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import com.hulkhiretech.payments.constant.Constant;
import com.hulkhiretech.payments.http.HttpRequest;
import com.hulkhiretech.payments.http.HttpServiceEngine;
import com.hulkhiretech.payments.paypal.res.PaypalOAuthToken;
import com.hulkhiretech.payments.util.JsonUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class TokenService {

	private final HttpServiceEngine httpServiceEngine;

	//TODO, implement Redis based and take care of token expiry
	private static String accessToken;
	
	@Value("${paypal.client.id}")
	private String clientId;
	
	@Value("${paypal.client.secret}")
	private String clientSecret;
	
	@Value("${paypal.oauth.url}")
	private String outhUrl;
	
	private final JsonUtil jsonUtil;

	
	 
	//return access token string
	
	public String getAccessToken() {
		log.info("Retrieving AccessToken from TokenService");

		if (accessToken != null) {
			log.info("Returning cached AccessToken");
			return accessToken;
		}
		
		log.info("No cached AccessToken found, calling OAuth service");
		

		HttpHeaders headers = new HttpHeaders();
		headers.setBasicAuth(clientId, clientSecret);
		headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

		MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
		formData.add(Constant.GRANT_TYPE, Constant.CLIENT_CREDENTIALS);

		HttpRequest httpRequest = new HttpRequest();
		httpRequest.setMethod(HttpMethod.POST);
		httpRequest.setUrl(outhUrl);
		httpRequest.setHeaders(headers);
		httpRequest.setBody(formData);
		
		log.info("Prepared HttpRequest for OAuth: {}", httpRequest);

		ResponseEntity<String> httpResponse = httpServiceEngine.makeHttpCall(httpRequest);
		log.info("HTTP Response from HttpServiceEngine: {}", httpResponse);

		String tokenBody = httpResponse.getBody();
		log.info("Access token retrived: {}", tokenBody);
		
		
		PaypalOAuthToken token = jsonUtil.fromJson(tokenBody, PaypalOAuthToken.class);
     	accessToken = token.getAccessToken();
		log.info("Caching AccessToken for future use");
		return accessToken;
	
	}
}
