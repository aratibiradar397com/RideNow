package com.ridenow.api;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import com.ridenow.api.service.RazorpayGatewayClient;

class RazorpayGatewayClientTest {
    @Test
    void acceptsOnlyMatchingCheckoutSignature() throws Exception {
        String secret = "test-razorpay-secret";
        String orderId = "order_test123";
        String paymentId = "pay_test456";
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = HexFormat.of().formatHex(
            mac.doFinal((orderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8))
        );
        RazorpayGatewayClient gateway = new RazorpayGatewayClient(
            RestClient.builder(), "rzp_test_key", secret
        );

        assertTrue(gateway.hasValidSignature(orderId, paymentId, signature));
        assertFalse(gateway.hasValidSignature(orderId, paymentId, "not-a-signature"));
        assertFalse(gateway.hasValidSignature(orderId, "pay_tampered", signature));
    }
}
