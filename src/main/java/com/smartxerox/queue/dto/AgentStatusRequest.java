package com.smartxerox.queue.dto;

import com.smartxerox.queue.enums.PrintJobStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
public record AgentStatusRequest(@NotNull PrintJobStatus status, @Size(max=500) String failureReason) {}
