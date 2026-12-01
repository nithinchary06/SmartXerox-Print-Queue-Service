package com.smartxerox.queue.repository;

import com.smartxerox.queue.entity.PrintJob;
import com.smartxerox.queue.enums.PrintJobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
public interface PrintJobRepository extends JpaRepository<PrintJob, UUID> {
    Optional<PrintJob> findByIdempotencyKey(String key);
    boolean existsByOrderId(UUID orderId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select j from PrintJob j where j.printerId = :printerId and j.status = :status order by j.createdAt asc")
    List<PrintJob> findQueuedForUpdate(UUID printerId, PrintJobStatus status);
    List<PrintJob> findByShopIdOrderByCreatedAtDesc(UUID shopId);
}
