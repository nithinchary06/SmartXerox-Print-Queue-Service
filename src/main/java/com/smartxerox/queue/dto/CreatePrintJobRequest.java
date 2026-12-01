package com.smartxerox.queue.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
public record CreatePrintJobRequest(@NotNull UUID orderId, @NotBlank String orderAccessToken,
                                   @NotNull UUID printerId, @NotBlank @Size(max=100) String idempotencyKey) {}
