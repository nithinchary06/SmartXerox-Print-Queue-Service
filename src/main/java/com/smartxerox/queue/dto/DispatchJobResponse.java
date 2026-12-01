package com.smartxerox.queue.dto;

import com.smartxerox.queue.enums.PaperSize;
import com.smartxerox.queue.enums.PrintSides;
import java.util.UUID;
public record DispatchJobResponse(UUID jobId, UUID orderId, UUID printerId, UUID documentId,
                                 int documentPageCount, int selectedPageCount, int copies,
                                 boolean color, PaperSize paperSize, PrintSides sides) {}
