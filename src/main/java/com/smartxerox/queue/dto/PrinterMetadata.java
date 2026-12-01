package com.smartxerox.queue.dto;
import java.util.UUID;
public record PrinterMetadata(UUID printerId, UUID shopId, String name, String model, String status,
                              boolean colorSupported, boolean duplexSupported, java.util.List<String> supportedPaperSizes) {}
