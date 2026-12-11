package com.ridenow.api.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.fasterxml.jackson.databind.JsonNode;
import com.ridenow.api.exception.ApiException;

@Component
public class RazorpayGatewayClient {
    private final RestClient restClient;
    private final String keyId;
    private final String keySecret;

    public RazorpayGatewayClient(
        RestClient.Builder restClientBuilder,
        @Value("${ridenow.razorpay.key-id:}") String keyId,
        @Value("${ridenow.razorpay.key-secret:}") String keySecret
    ) {
        this.keyId = keyId;
        this.keySecret = keySecret;
        this.restClient = restClientBuilder
            .baseUrl("https://api.razorpay.com/v1")
            .defaultHeaders(headers -> headers.setBasicAuth(keyId, keySecret))
            .build();
    }

    public String createOrder(long amountMinor, String receipt, String bookingId) {
        requireCredentials();
        try {
            JsonNode response = restClient.post()
                .uri("/orders")
                .body(Map.of(
                    "amount", amountMinor,
                    "currency", "INR",
                    "receipt", receipt,
                    "notes", Map.of("booking_id", bookingId, "purpose", "rental")
                ))
                .retrieve()
                .body(JsonNode.class);
            String orderId = response == null ? null : response.path("id").asText(null);
            if (orderId == null || orderId.isBlank()) {
                throw gatewayFailure();
            }
            return orderId;
        } catch (RestClientResponseException exception) {
            throw gatewayFailure();
        }
    }

    public VerifiedPayment verifyCapturedPayment(String orderId, String paymentId, long expectedAmount) {
        requireCredentials();
        try {
            JsonNode payment = restClient.get()
                .uri("/payments/{paymentId}", paymentId)
                .retrieve()
                .body(JsonNode.class);
            if (payment == null
                || !orderId.equals(payment.path("order_id").asText())
                || payment.path("amount").asLong(-1) != expectedAmount
                || !"INR".equals(payment.path("currency").asText())
                || !paymentId.equals(payment.path("id").asText())) {
                throw ApiException.conflict("The payment does not match the booking amount or order.");
            }

            String status = payment.path("status").asText();
            if ("authorized".equals(status)) {
                restClient.post()
                    .uri("/payments/{paymentId}/capture", paymentId)
                    .body(Map.of("amount", expectedAmount, "currency", "INR"))
                    .retrieve()
                    .body(JsonNode.class);
                payment = restClient.get()
                    .uri("/payments/{paymentId}", paymentId)
                    .retrieve()
                    .body(JsonNode.class);
                status = payment == null ? "" : payment.path("status").asText();
            }
            if (!"captured".equals(status)) {
                throw ApiException.conflict("The rental payment has not been captured by the payment provider.");
            }
            return new VerifiedPayment(paymentId);
        } catch (RestClientResponseException exception) {
            throw gatewayFailure();
        }
    }

    public boolean hasValidSignature(String orderId, String paymentId, String signature) {
        requireCredentials();
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal((orderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8));
            byte[] supplied = HexFormat.of().parseHex(signature);
            return MessageDigest.isEqual(expected, supplied);
        } catch (IllegalArgumentException exception) {
            return false;
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to verify Razorpay payment signature.", exception);
        }
    }

    public String keyId() {
        requireCredentials();
        return keyId;
    }

    private void requireCredentials() {
        if (keyId.isBlank() || keySecret.isBlank()) {
            throw new ApiException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "PAYMENT_CONFIGURATION_MISSING",
                "Razorpay sandbox credentials are not configured on the backend."
            );
        }
    }

    private ApiException gatewayFailure() {
        return new ApiException(
            HttpStatus.BAD_GATEWAY,
            "PAYMENT_PROVIDER_UNAVAILABLE",
            "The payment provider could not complete the request. Retry or contact support."
        );
    }

    public record VerifiedPayment(String paymentId) {
    }
}
