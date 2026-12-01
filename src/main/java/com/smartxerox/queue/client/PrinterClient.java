package com.smartxerox.queue.client;

import com.smartxerox.queue.dto.PrinterReadinessRequest;
import com.smartxerox.queue.dto.PrinterReadinessResponse;
import com.smartxerox.queue.dto.PrinterConsumeRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class PrinterClient {
    private final RestClient client; private final String adminKey;
    public PrinterClient(@Value("${smartxerox.clients.printer-url}") String baseUrl,
                         @Value("${smartxerox.clients.printer-admin-key:}") String adminKey) {
        client = RestClient.builder().baseUrl(baseUrl).build(); this.adminKey = adminKey;
    }
    public com.smartxerox.queue.dto.PrinterMetadata getPrinter(String printerId) {
        try { return client.get().uri("/api/v1/printers/{id}", printerId).retrieve().body(com.smartxerox.queue.dto.PrinterMetadata.class); }
        catch (RestClientException e) { throw new QueueExternalServiceException("Printer lookup failed", e); }
    }
    public PrinterReadinessResponse readiness(String printerId, PrinterReadinessRequest request) {
        try { return client.post().uri("/api/v1/printers/{id}/readiness", printerId).body(request)
                .retrieve().body(PrinterReadinessResponse.class); }
        catch (RestClientException e) { throw new QueueExternalServiceException("Printer readiness service unavailable", e); }
    }
    public void consume(String printerId, PrinterConsumeRequest request) {
        try { client.post().uri("/api/v1/printers/{id}/inventory/consume", printerId)
                .header("X-Printer-Admin-Key", adminKey).body(request).retrieve().toBodilessEntity(); }
        catch (RestClientException e) { throw new QueueExternalServiceException("Paper consumption failed", e); }
    }
}
