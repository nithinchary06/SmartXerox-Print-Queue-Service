package com.smartxerox.queue.entity;

import com.smartxerox.queue.enums.PrintJobStatus;
import com.smartxerox.queue.enums.PaperSize;
import com.smartxerox.queue.enums.PrintSides;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "print_jobs", uniqueConstraints = {
        @UniqueConstraint(name = "uk_print_job_idempotency", columnNames = "idempotency_key"),
        @UniqueConstraint(name = "uk_print_job_order", columnNames = "order_id")
})
public class PrintJob {
    @Id private UUID id;
    @Column(nullable = false) private UUID orderId;
    @Column(nullable = false) private UUID shopId;
    @Column(nullable = false) private UUID printerId;
    @Column(nullable = false) private UUID documentId;
    @Column(nullable = false, length = 64) private String documentSha256;
    @Column(nullable = false) private int documentPageCount;
    @Column(nullable = false) private int selectedPageCount;
    @Column(nullable = false) private int copies;
    @Column(nullable = false) private boolean color;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 8) private PaperSize paperSize;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 8) private PrintSides sides;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private PrintJobStatus status;
    @Column(nullable = false, length = 100) private String idempotencyKey;
    @Column(nullable = false, length = 64) private String orderAccessTokenHash;
    @Column(length = 500) private String failureReason;
    @Column(nullable = false, updatable = false) private Instant createdAt;
    @Column(nullable = false) private Instant updatedAt;
    @Column private Instant dispatchedAt;
    @Column private Instant startedAt;
    @Column private Instant completedAt;
    @PrePersist void createDates() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void updateDate() { updatedAt = Instant.now(); }
    public UUID getId() { return id; } public void setId(UUID id) { this.id = id; }
    public UUID getOrderId() { return orderId; } public void setOrderId(UUID orderId) { this.orderId = orderId; }
    public UUID getShopId() { return shopId; } public void setShopId(UUID shopId) { this.shopId = shopId; }
    public UUID getPrinterId() { return printerId; } public void setPrinterId(UUID printerId) { this.printerId = printerId; }
    public UUID getDocumentId() { return documentId; } public void setDocumentId(UUID documentId) { this.documentId = documentId; }
    public String getDocumentSha256() { return documentSha256; } public void setDocumentSha256(String value) { documentSha256 = value; }
    public int getDocumentPageCount() { return documentPageCount; } public void setDocumentPageCount(int value) { documentPageCount = value; }
    public int getSelectedPageCount() { return selectedPageCount; } public void setSelectedPageCount(int value) { selectedPageCount = value; }
    public int getCopies() { return copies; } public void setCopies(int copies) { this.copies = copies; }
    public boolean isColor() { return color; } public void setColor(boolean color) { this.color = color; }
    public PaperSize getPaperSize() { return paperSize; } public void setPaperSize(PaperSize value) { paperSize = value; }
    public PrintSides getSides() { return sides; } public void setSides(PrintSides value) { sides = value; }
    public PrintJobStatus getStatus() { return status; } public void setStatus(PrintJobStatus status) { this.status = status; }
    public String getIdempotencyKey() { return idempotencyKey; } public void setIdempotencyKey(String value) { idempotencyKey = value; }
    public String getOrderAccessTokenHash() { return orderAccessTokenHash; } public void setOrderAccessTokenHash(String value) { orderAccessTokenHash = value; }
    public String getFailureReason() { return failureReason; } public void setFailureReason(String value) { failureReason = value; }
    public Instant getCreatedAt() { return createdAt; } public Instant getUpdatedAt() { return updatedAt; }
    public Instant getDispatchedAt() { return dispatchedAt; } public void setDispatchedAt(Instant value) { dispatchedAt = value; }
    public Instant getStartedAt() { return startedAt; } public void setStartedAt(Instant value) { startedAt = value; }
    public Instant getCompletedAt() { return completedAt; } public void setCompletedAt(Instant value) { completedAt = value; }
}
