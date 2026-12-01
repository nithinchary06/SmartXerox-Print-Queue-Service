package com.smartxerox.queue.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartxerox.queue.client.DocumentClient;
import com.smartxerox.queue.client.OrderClient;
import com.smartxerox.queue.client.PaymentClient;
import com.smartxerox.queue.client.PrinterClient;
import com.smartxerox.queue.dto.*;
import com.smartxerox.queue.enums.PrintJobStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PrintJobControllerIntegrationTest {
    private static final String ORDER_TOKEN = "order-access-token";
    private static final String AGENT_KEY = "test-print-agent";
    private static final String ADMIN_KEY = "test-queue-admin";
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @MockitoBean OrderClient orders;
    @MockitoBean DocumentClient documents;
    @MockitoBean PrinterClient printers;
    @MockitoBean PaymentClient payments;

    UUID orderId; UUID shopId; UUID printerId; UUID documentId;
    byte[] pdfBytes;

    @BeforeEach
    void setUp() throws Exception {
        orderId = UUID.randomUUID(); shopId = UUID.randomUUID(); printerId = UUID.randomUUID(); documentId = UUID.randomUUID();
        pdfBytes = "%PDF-1.7 test".getBytes(StandardCharsets.UTF_8);
        String hash = sha256(pdfBytes);
        OrderSnapshot order = orderSnapshot("PAID", hash);
        when(orders.getOrder(orderId.toString(), ORDER_TOKEN)).thenReturn(order);
        when(documents.metadata(documentId.toString())).thenReturn(new DocumentMetadata(documentId, "test.pdf", "application/pdf", pdfBytes.length, hash, 4, "CLEAN"));
        when(documents.download(documentId.toString())).thenReturn(pdfBytes);
        when(printers.getPrinter(printerId.toString())).thenReturn(new PrinterMetadata(printerId, shopId, "Printer", "Model", "ONLINE", false, true, java.util.List.of("A4", "A3")));
        when(printers.readiness(anyString(), any())).thenReturn(new PrinterReadinessResponse(printerId, "ONLINE", true, 4, 100, "A4", "DUPLEX", false, java.util.List.of()));
        when(payments.getByOrder(orderId.toString())).thenReturn(new PaymentSnapshot(UUID.randomUUID(), orderId, "VERIFIED", "MOCK", "GW-1"));
    }

    @Test
    void healthIsPublic() throws Exception { mvc.perform(get("/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP")); }

    @Test
    void createJobValidatesDependenciesAndIdempotency() throws Exception {
        CreatePrintJobRequest request = request("create-key");
        String body = mvc.perform(post("/api/v1/print-jobs").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(request)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("QUEUED"))
                .andExpect(jsonPath("$.selectedPageCount").value(4)).andReturn().getResponse().getContentAsString();
        PrintJobResponse first = mapper.readValue(body, PrintJobResponse.class);
        PrintJobResponse second = mapper.readValue(mvc.perform(post("/api/v1/print-jobs")
                .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(request)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), PrintJobResponse.class);
        assertEquals(first.jobId(), second.jobId());
        verify(orders, times(1)).updateStatus(orderId.toString(), "QUEUED");
    }

    @Test
    void printerFromAnotherShopIsRejected() throws Exception {
        when(printers.getPrinter(printerId.toString())).thenReturn(new PrinterMetadata(printerId, UUID.randomUUID(), "Other", "Model", "ONLINE", false, true, java.util.List.of("A4")));
        mvc.perform(post("/api/v1/print-jobs").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(request("cross-shop-key"))))
                .andExpect(status().isConflict());
    }

    @Test
    void jobTrackingRequiresOrderAccessToken() throws Exception {
        PrintJobResponse job = createJob("tracking-key");
        mvc.perform(get("/api/v1/print-jobs/" + job.jobId()).header("X-Order-Access-Token", "wrong"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/print-jobs/" + job.jobId()).header("X-Order-Access-Token", ORDER_TOKEN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("QUEUED"));
    }

    @Test
    void agentRequiresKeyAndCanDispatchSecureDocument() throws Exception {
        PrintJobResponse job = createJob("agent-key");
        mvc.perform(get("/api/v1/print-jobs/agent/next").param("printerId", printerId.toString()))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/print-jobs/agent/next").param("printerId", printerId.toString()).header("X-Print-Agent-Key", AGENT_KEY))
                .andExpect(status().isOk()).andExpect(jsonPath("$.jobId").value(job.jobId().toString()));
        mvc.perform(get("/api/v1/print-jobs/agent/" + job.jobId() + "/document").header("X-Print-Agent-Key", AGENT_KEY))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF)).andExpect(content().bytes(pdfBytes));
    }

    @Test
    void printStartConsumesPaperAndCompletionUpdatesOrder() throws Exception {
        PrintJobResponse job = createJob("complete-key"); dispatch(job.jobId());
        mvc.perform(patch("/api/v1/print-jobs/agent/" + job.jobId() + "/status").header("X-Print-Agent-Key", AGENT_KEY)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"PRINTING\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PRINTING"));
        verify(printers).consume(eq(printerId.toString()), any(PrinterConsumeRequest.class));
        verify(orders).updateStatus(orderId.toString(), "PRINTING");
        mvc.perform(patch("/api/v1/print-jobs/agent/" + job.jobId() + "/status").header("X-Print-Agent-Key", AGENT_KEY)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
        verify(orders).updateStatus(orderId.toString(), "READY_FOR_PICKUP");
    }

    @Test
    void printFailureInitiatesRefundBeforeFailingOrder() throws Exception {
        PrintJobResponse job = createJob("failed-key"); dispatch(job.jobId());
        mvc.perform(patch("/api/v1/print-jobs/agent/" + job.jobId() + "/status").header("X-Print-Agent-Key", AGENT_KEY)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"FAILED\",\"failureReason\":\"Paper jam\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FAILED"));
        verify(payments).refund(anyString());
        verify(orders).updateStatus(orderId.toString(), "FAILED");
    }

    @Test
    void uncleanDocumentAndPrinterNotReadyBlockJob() throws Exception {
        when(documents.metadata(documentId.toString())).thenReturn(new DocumentMetadata(documentId, "test.pdf", "application/pdf", 100,
                "a".repeat(64), 4, "INFECTED"));
        mvc.perform(post("/api/v1/print-jobs").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(request("infected-key"))))
                .andExpect(status().isUnprocessableEntity());

        when(documents.metadata(documentId.toString())).thenReturn(new DocumentMetadata(documentId, "test.pdf", "application/pdf", 100,
                sha256(pdfBytes), 4, "CLEAN"));
        when(printers.readiness(anyString(), any())).thenReturn(new PrinterReadinessResponse(printerId, "OFFLINE", false, 4, 0, "A4", "DUPLEX", false, java.util.List.of("Printer is not online")));
        mvc.perform(post("/api/v1/print-jobs").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(request("offline-key"))))
                .andExpect(status().isConflict());
    }

    @Test
    void downloadedDocumentHashMismatchIsRejected() throws Exception {
        PrintJobResponse job = createJob("hash-key"); dispatch(job.jobId());
        when(documents.download(documentId.toString())).thenReturn("tampered".getBytes(StandardCharsets.UTF_8));
        mvc.perform(get("/api/v1/print-jobs/agent/" + job.jobId() + "/document").header("X-Print-Agent-Key", AGENT_KEY))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void shopListRequiresAdminKey() throws Exception {
        createJob("list-key");
        mvc.perform(get("/api/v1/print-jobs/shop/" + shopId)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/print-jobs/shop/" + shopId).header("X-Print-Queue-Admin-Key", ADMIN_KEY))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].shopId").value(shopId.toString()));
    }

    private CreatePrintJobRequest request(String key) { return new CreatePrintJobRequest(orderId, ORDER_TOKEN, printerId, key); }
    private PrintJobResponse createJob(String key) throws Exception {
        String body = mvc.perform(post("/api/v1/print-jobs").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(request(key)))).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return mapper.readValue(body, PrintJobResponse.class);
    }
    private void dispatch(UUID jobId) throws Exception {
        mvc.perform(get("/api/v1/print-jobs/agent/next").param("printerId", printerId.toString()).header("X-Print-Agent-Key", AGENT_KEY))
                .andExpect(status().isOk()).andExpect(jsonPath("$.jobId").value(jobId.toString()));
    }
    private OrderSnapshot orderSnapshot(String status, String hash) {
        return new OrderSnapshot(orderId, shopId, documentId, hash, status, "VERIFIED",
                new OrderSnapshot.QuoteSnapshot("INR", 4, 4, 1, false, "A4", "DUPLEX", "2.00"));
    }
    private String sha256(byte[] bytes) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
}
