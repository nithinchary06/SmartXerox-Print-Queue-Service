package com.smartxerox.queue.controller;

import com.smartxerox.queue.dto.*;
import com.smartxerox.queue.enums.PrintJobStatus;
import com.smartxerox.queue.service.PrintQueueService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/print-jobs")
public class PrintJobController {
    private final PrintQueueService service;
    public PrintJobController(PrintQueueService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<PrintJobResponse> create(@Valid @RequestBody CreatePrintJobRequest request) {
        return ResponseEntity.status(201).body(service.create(request));
    }
    @GetMapping("/{jobId}")
    public PrintJobResponse get(@PathVariable UUID jobId,
            @RequestHeader(name="X-Order-Access-Token", required=false) String token) { return service.get(jobId, token); }
    @GetMapping("/shop/{shopId}") public List<PrintJobResponse> list(@PathVariable UUID shopId) { return service.listByShop(shopId); }
    @GetMapping("/agent/next")
    public ResponseEntity<DispatchJobResponse> next(@RequestParam UUID printerId) {
        DispatchJobResponse job = service.next(printerId);
        return job == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(job);
    }
    @GetMapping("/agent/{jobId}/document")
    public ResponseEntity<byte[]> document(@PathVariable UUID jobId) {
        byte[] bytes = service.document(jobId);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CACHE_CONTROL, "no-store, no-cache, must-revalidate")
                .header(HttpHeaders.PRAGMA, "no-cache").body(bytes);
    }
    @PatchMapping("/agent/{jobId}/status")
    public PrintJobResponse updateAgentStatus(@PathVariable UUID jobId, @Valid @RequestBody AgentStatusRequest request) {
        return service.updateAgentStatus(jobId, request.status(), request.failureReason());
    }
}
