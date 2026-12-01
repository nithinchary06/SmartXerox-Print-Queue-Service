package com.smartxerox.queue.dto;
import java.util.UUID;
public record PrinterConsumeRequest(UUID orderId, int pages, int copies, String paperSize,
                                   String sides, boolean color, String idempotencyKey, String actor) {}
