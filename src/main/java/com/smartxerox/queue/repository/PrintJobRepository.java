package com.smartxerox.queue.repository;

import com.smartxerox.queue.entity.PrintJob;
import com.smartxerox.queue.enums.PrintJobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
public interface PrintJobRepository extends JpaRepository<PrintJob, UUID> {
    Optional<PrintJob> findByIdempotencyKey(String key);
    List<PrintJob> findByPrinterIdAndStatusOrderByCreatedAtAsc(UUID printerId, PrintJobStatus status);
    List<PrintJob> findByShopIdOrderByCreatedAtDesc(UUID shopId);
}
