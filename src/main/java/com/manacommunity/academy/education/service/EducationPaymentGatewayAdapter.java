package com.manacommunity.academy.education.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;

@Slf4j
@Component
public class EducationPaymentGatewayAdapter {
    public static final String PROVIDER_CASHFREE = "CASHFREE";
    public static final String PROVIDER_RAZORPAY = "RAZORPAY";

    public record GatewayOrderResult(
            String provider,
            String gatewayOrderId,
            String paymentSessionId,
            String gatewayKeyId,
            String environment
    ) {}

    public Map<String, Object> resolveCheckoutOptions(long communityId) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("primaryGateway", PROVIDER_CASHFREE);
        out.put("gatewayOptions", List.of(PROVIDER_CASHFREE));
        out.put("cashfreeConfigured", false);
        out.put("razorpayConfigured", false);
        out.put("manualPaymentEnabled", true);
        out.put("manualPaymentModes", List.of("UPI", "BANK_TRANSFER", "CASH", "CHEQUE"));
        return out;
    }

    public String selectProvider(long communityId, String requestedProvider) {
        if (requestedProvider != null && !requestedProvider.isBlank()) {
            String upper = requestedProvider.trim().toUpperCase(Locale.ROOT);
            if (!PROVIDER_CASHFREE.equals(upper) && !PROVIDER_RAZORPAY.equals(upper)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported payment gateway provider: " + upper);
            }
            return upper;
        }
        return PROVIDER_CASHFREE;
    }

    public GatewayOrderResult createOrder(
            long communityId,
            long institutionId,
            long feeInvoiceId,
            long actorUserId,
            String payerEmail,
            String payerPhone,
            BigDecimal amount,
            String requestedProvider
    ) {
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Online payment gateway should be invoked via mana-community-payment microservice");
    }

    public String verifyGatewayPayment(
            String provider,
            String gatewayOrderId,
            String gatewayPaymentId,
            String gatewaySignature
    ) {
        if (gatewayPaymentId == null || gatewayPaymentId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "gatewayPaymentId is required");
        }
        return gatewayPaymentId;
    }

    public boolean isCashfreeConfigured() {
        return false;
    }

    public boolean isRazorpayConfigured() {
        return false;
    }

    public boolean isAnyGatewayConfigured() {
        return false;
    }
}
