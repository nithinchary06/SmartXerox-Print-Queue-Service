package com.smartxerox.queue.dto;

import com.smartxerox.queue.enums.PrintJobStatus;
import com.smartxerox.queue.enums.PaperSize;
import com.smartxerox.queue.enums.PrintSides;
import java.time.Instant;
import java.util.UUID;
public record PrintJobResponse(UUID jobId, UUID orderId, UUID shopId, UUID printerId, UUID documentId,
                              int documentPageCount, int selectedPageCount, int copies, boolean color,
                              PaperSize paperSize, PrintSides sides, PrintJobStatus status,
                              String failureReason, Instant createdAt, Instant updatedAt,
                              Instant dispatchedAt, Instant startedAt, Instant completedAt) {}
