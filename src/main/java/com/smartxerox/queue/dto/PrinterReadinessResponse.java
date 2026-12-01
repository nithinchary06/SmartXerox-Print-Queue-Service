package com.smartxerox.queue.dto;
import java.util.List;
import java.util.UUID;
public record PrinterReadinessResponse(UUID printerId, String printerStatus, boolean ready,
                                      int sheetsRequired, int availableSheets, String paperSize,
                                      String sides, boolean color, List<String> reasons) {}
