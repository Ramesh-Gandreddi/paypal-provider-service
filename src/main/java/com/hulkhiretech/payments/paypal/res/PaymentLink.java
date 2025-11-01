package com.hulkhiretech.payments.paypal.res;

import lombok.Data;

@Data
public class PaymentLink {
    private String href;
    private String rel;
    private String method;
}