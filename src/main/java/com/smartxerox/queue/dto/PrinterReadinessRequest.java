package com.smartxerox.queue.dto;
public record PrinterReadinessRequest(int pages, int copies, String paperSize, String sides, boolean color) {}
