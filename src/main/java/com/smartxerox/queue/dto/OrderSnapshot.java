package com.smartxerox.queue.dto;

import java.util.UUID;
public record OrderSnapshot(UUID orderId, UUID shopId, UUID documentId, String documentSha256,
                           String status, String paymentStatus, QuoteSnapshot quote) {
    public record QuoteSnapshot(String currency, int documentPageCount, int selectedPageCount,
                               int copies, boolean color, String paperSize, String sides, String total) {}
}
