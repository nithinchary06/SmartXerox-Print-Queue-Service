package com.smartxerox.queue.client;

import com.smartxerox.queue.dto.OrderSnapshot;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class OrderClient {
    private final RestClient client; private final String adminKey;
    public OrderClient(@Value("${smartxerox.clients.order-url}") String baseUrl,
                      @Value("${smartxerox.clients.order-admin-key:}") String adminKey) {
        client = RestClient.builder().baseUrl(baseUrl).build(); this.adminKey = adminKey;
    }
    public OrderSnapshot getOrder(String orderId, String accessToken) {
        try { return client.get().uri("/api/v1/orders/{id}", orderId).header("X-Order-Access-Token", accessToken)
                .retrieve().body(OrderSnapshot.class); }
        catch (RestClientException e) { throw new QueueExternalServiceException("Order service unavailable or order access failed", e); }
    }
    public void updateStatus(String orderId, String status) {
        try { client.patch().uri("/api/v1/orders/{id}/status", orderId).header("X-Order-Admin-Key", adminKey)
                .body(java.util.Map.of("status", status)).retrieve().toBodilessEntity(); }
        catch (RestClientException e) { throw new QueueExternalServiceException("Order status update failed", e); }
    }
}
