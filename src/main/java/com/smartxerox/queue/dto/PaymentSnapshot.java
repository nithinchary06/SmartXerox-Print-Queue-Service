package com.smartxerox.queue.dto;
import java.util.UUID;
public record PaymentSnapshot(UUID paymentId, UUID orderId, String status, String gateway, String gatewayPaymentId) {}
