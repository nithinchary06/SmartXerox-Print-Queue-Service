package com.smartxerox.queue.client;

import com.smartxerox.queue.dto.PaymentSnapshot;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class PaymentClient {
    private final RestClient client; private final String adminKey;
    public PaymentClient(@Value("${smartxerox.clients.payment-url}") String baseUrl,
                        @Value("${smartxerox.clients.payment-admin-key:}") String adminKey) {
        client = RestClient.builder().baseUrl(baseUrl).build(); this.adminKey = adminKey;
    }
    public PaymentSnapshot getByOrder(String orderId) {
        try { return client.get().uri("/api/v1/payments/internal/order/{id}", orderId)
                .header("X-Payment-Admin-Key", adminKey).retrieve().body(PaymentSnapshot.class); }
        catch (RestClientException e) { throw new QueueExternalServiceException("Payment service lookup failed", e); }
    }
    public void refund(String paymentId) {
        try { client.post().uri("/api/v1/payments/{id}/refund", paymentId)
                .header("X-Payment-Admin-Key", adminKey).retrieve().toBodilessEntity(); }
        catch (RestClientException e) { throw new QueueExternalServiceException("Refund initiation failed", e); }
    }
}
