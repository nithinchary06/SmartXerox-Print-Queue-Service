package com.smartxerox.queue.service;

import com.smartxerox.queue.client.*;
import com.smartxerox.queue.dto.*;
import com.smartxerox.queue.entity.PrintJob;
import com.smartxerox.queue.enums.PrintJobStatus;
import com.smartxerox.queue.enums.PaperSize;
import com.smartxerox.queue.enums.PrintSides;
import com.smartxerox.queue.repository.PrintJobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class PrintQueueService {
    private final PrintJobRepository jobs;
    private final OrderClient orders;
    private final DocumentClient documents;
    private final PrinterClient printers;
    private final PaymentClient payments;

    public PrintQueueService(PrintJobRepository jobs, OrderClient orders, DocumentClient documents,
                             PrinterClient printers, PaymentClient payments) {
        this.jobs = jobs; this.orders = orders; this.documents = documents; this.printers = printers; this.payments = payments;
    }

    public PrintJobResponse create(CreatePrintJobRequest request) {
        var existing = jobs.findByIdempotencyKey(request.idempotencyKey());
        if (existing.isPresent()) {
            PrintJob prior = existing.get();
            if (!prior.getOrderId().equals(request.orderId()) || !prior.getPrinterId().equals(request.printerId())
                    || !MessageDigest.isEqual(prior.getOrderAccessTokenHash().getBytes(StandardCharsets.UTF_8), hash(request.orderAccessToken()).getBytes(StandardCharsets.UTF_8)))
                throw new PrintJobConflictException("Idempotency key was used for another order or printer");
            return toResponse(prior);
        }
        if (jobs.existsByOrderId(request.orderId())) throw new PrintJobConflictException("Order already has a print job");
        OrderSnapshot order = orders.getOrder(request.orderId().toString(), request.orderAccessToken());
        if (order == null || !request.orderId().equals(order.orderId()) || order.quote() == null)
            throw new QueueExternalServiceException("Order service returned incomplete order data", null);
        if (!"PAID".equals(order.status()) && !"QUEUED".equals(order.status()))
            throw new PrintJobConflictException("Order must be paid before it can be queued");
        if (!"VERIFIED".equals(order.paymentStatus())) throw new PrintJobConflictException("Order payment is not verified");

        DocumentMetadata document = documents.metadata(order.documentId().toString());
        if (document == null || !order.documentId().equals(document.id()) || !"CLEAN".equalsIgnoreCase(document.scanStatus()))
            throw new PrintJobInvalidException("Document is not clean or available for printing");
        if (document.pageCount() != order.quote().documentPageCount() || !document.sha256().equals(order.documentSha256()))
            throw new PrintJobInvalidException("Document integrity does not match the order snapshot");

        var printer = printers.getPrinter(request.printerId().toString());
        if (printer == null || !order.shopId().equals(printer.shopId())) throw new PrintJobConflictException("Printer does not belong to the order shop");
        PrinterReadinessRequest readinessRequest = new PrinterReadinessRequest(order.quote().selectedPageCount(),
                order.quote().copies(), order.quote().paperSize(), order.quote().sides(), order.quote().color());
        PrinterReadinessResponse readiness = printers.readiness(request.printerId().toString(), readinessRequest);
        if (readiness == null || !readiness.ready()) throw new PrintJobConflictException(readiness == null
                ? "Printer readiness could not be verified" : String.join("; ", readiness.reasons()));

        if ("PAID".equals(order.status())) orders.updateStatus(order.orderId().toString(), "QUEUED");
        PrintJob job = new PrintJob();
        job.setId(UUID.randomUUID()); job.setOrderId(order.orderId()); job.setShopId(order.shopId());
        job.setPrinterId(request.printerId()); job.setDocumentId(order.documentId()); job.setDocumentSha256(order.documentSha256());
        job.setDocumentPageCount(order.quote().documentPageCount()); job.setSelectedPageCount(order.quote().selectedPageCount());
        job.setCopies(order.quote().copies()); job.setColor(order.quote().color());
        job.setPaperSize(PaperSize.valueOf(order.quote().paperSize())); job.setSides(PrintSides.valueOf(order.quote().sides()));
        job.setStatus(PrintJobStatus.QUEUED); job.setIdempotencyKey(request.idempotencyKey());
        job.setOrderAccessTokenHash(hash(request.orderAccessToken()));
        return toResponse(jobs.save(job));
    }

    @Transactional(readOnly = true)
    public PrintJobResponse get(UUID jobId, String orderToken) {
        PrintJob job = find(jobId);
        if (orderToken == null || orderToken.isBlank() || !MessageDigest.isEqual(job.getOrderAccessTokenHash().getBytes(StandardCharsets.UTF_8), hash(orderToken).getBytes(StandardCharsets.UTF_8)))
            throw new PrintJobAccessException("Valid order access token required");
        return toResponse(job);
    }

    public DispatchJobResponse next(UUID printerId) {
        List<PrintJob> queue = jobs.findQueuedForUpdate(printerId, PrintJobStatus.QUEUED);
        if (queue.isEmpty()) return null;
        PrintJob job = queue.get(0);
        job.setStatus(PrintJobStatus.DISPATCHED); job.setDispatchedAt(Instant.now());
        jobs.save(job);
        return toDispatch(job);
    }

    @Transactional(readOnly = true)
    public byte[] document(UUID jobId) {
        PrintJob job = find(jobId);
        if (job.getStatus() != PrintJobStatus.DISPATCHED && job.getStatus() != PrintJobStatus.PRINTING)
            throw new PrintJobConflictException("Document is available only for dispatched or printing jobs");
        byte[] bytes = documents.download(job.getDocumentId().toString());
        if (bytes == null || !hashBytes(bytes).equalsIgnoreCase(job.getDocumentSha256()))
            throw new PrintJobInvalidException("Downloaded document integrity check failed");
        return bytes;
    }

    public PrintJobResponse updateAgentStatus(UUID jobId, PrintJobStatus next, String failureReason) {
        PrintJob job = find(jobId);
        PrintJobStatus current = job.getStatus();
        boolean valid = (current == PrintJobStatus.DISPATCHED && (next == PrintJobStatus.PRINTING || next == PrintJobStatus.PAUSED || next == PrintJobStatus.FAILED))
                || (current == PrintJobStatus.PRINTING && (next == PrintJobStatus.COMPLETED || next == PrintJobStatus.FAILED || next == PrintJobStatus.PAUSED))
                || (current == PrintJobStatus.PAUSED && (next == PrintJobStatus.PRINTING || next == PrintJobStatus.FAILED));
        if (!valid) throw new PrintJobConflictException("Invalid print job state transition");

        if (next == PrintJobStatus.PRINTING) {
            PrinterReadinessRequest readinessRequest = readinessRequest(job);
            PrinterReadinessResponse readiness = printers.readiness(job.getPrinterId().toString(), readinessRequest);
            if (readiness == null || !readiness.ready()) throw new PrintJobConflictException(readiness == null
                    ? "Printer readiness could not be verified" : String.join("; ", readiness.reasons()));
            printers.consume(job.getPrinterId().toString(), new PrinterConsumeRequest(job.getOrderId(),
                    job.getSelectedPageCount(), job.getCopies(), job.getPaperSize().name(), job.getSides().name(),
                    job.isColor(), "print-job-" + job.getId() + "-paper-consumption", "print-agent"));
            if (job.getStartedAt() == null) {
                orders.updateStatus(job.getOrderId().toString(), "PRINTING");
                job.setStartedAt(Instant.now());
            }
        } else if (next == PrintJobStatus.COMPLETED) {
            orders.updateStatus(job.getOrderId().toString(), "READY_FOR_PICKUP");
            job.setCompletedAt(Instant.now());
        } else if (next == PrintJobStatus.FAILED) {
            initiateRefundAndFailOrder(job);
            job.setFailureReason(failureReason == null || failureReason.isBlank() ? "Print job failed" : failureReason);
        }
        job.setStatus(next);
        return toResponse(jobs.save(job));
    }

    @Transactional(readOnly = true)
    public List<PrintJobResponse> listByShop(UUID shopId) { return jobs.findByShopIdOrderByCreatedAtDesc(shopId).stream().map(this::toResponse).toList(); }

    private void initiateRefundAndFailOrder(PrintJob job) {
        PaymentSnapshot payment = payments.getByOrder(job.getOrderId().toString());
        if (payment == null) throw new QueueExternalServiceException("Payment service returned no payment", null);
        if ("VERIFIED".equals(payment.status())) payments.refund(payment.paymentId().toString());
        else if (!"REFUND_PENDING".equals(payment.status()) && !"REFUNDED".equals(payment.status()))
            throw new PrintJobConflictException("Payment is not eligible for refund after print failure");
        orders.updateStatus(job.getOrderId().toString(), "FAILED");
    }

    private PrinterReadinessRequest readinessRequest(PrintJob job) {
        return new PrinterReadinessRequest(job.getSelectedPageCount(), job.getCopies(), job.getPaperSize().name(), job.getSides().name(), job.isColor());
    }
    private PrintJob find(UUID id) { return jobs.findById(id).orElseThrow(() -> new PrintJobNotFoundException("Print job not found")); }
    private String hash(String token) { return hashBytes(token.getBytes(StandardCharsets.UTF_8)); }
    private String hashBytes(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (Exception e) { throw new IllegalStateException("SHA-256 unavailable", e); }
    }
    private PrintJobResponse toResponse(PrintJob j) {
        return new PrintJobResponse(j.getId(), j.getOrderId(), j.getShopId(), j.getPrinterId(), j.getDocumentId(),
                j.getDocumentPageCount(), j.getSelectedPageCount(), j.getCopies(), j.isColor(), j.getPaperSize(), j.getSides(),
                j.getStatus(), j.getFailureReason(), j.getCreatedAt(), j.getUpdatedAt(), j.getDispatchedAt(), j.getStartedAt(), j.getCompletedAt());
    }
    private DispatchJobResponse toDispatch(PrintJob j) {
        return new DispatchJobResponse(j.getId(), j.getOrderId(), j.getPrinterId(), j.getDocumentId(),
                j.getDocumentPageCount(), j.getSelectedPageCount(), j.getCopies(), j.isColor(), j.getPaperSize(), j.getSides());
    }
}
