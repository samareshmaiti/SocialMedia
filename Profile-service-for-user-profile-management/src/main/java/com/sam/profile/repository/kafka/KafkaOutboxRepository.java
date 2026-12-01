package com.sam.profile.repository.kafka;

import com.sam.profile.domain.kafka.KafkaOutboxEntity;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
@Repository public interface KafkaOutboxRepository extends JpaRepository<KafkaOutboxEntity,UUID> {
  @Query(value="""
    WITH picked AS (
      SELECT id FROM kafka_outbox
      WHERE ((status='PENDING' AND next_attempt_at <= now())
         OR (status='IN_FLIGHT' AND lease_until < now()))
      ORDER BY created_at
      FOR UPDATE SKIP LOCKED
      LIMIT :batchSize
    )
    UPDATE kafka_outbox o SET status='IN_FLIGHT', lease_until=now() + (:leaseSeconds * interval '1 second')
    FROM picked WHERE o.id=picked.id
    RETURNING o.*
    """, nativeQuery=true)
  List<KafkaOutboxEntity> claimBatch(@Param("batchSize") int batchSize,@Param("leaseSeconds") int leaseSeconds);
  @Modifying
  @Query("delete from KafkaOutboxEntity e where e.status='PUBLISHED' and e.publishedAt < :before")
  int purgePublishedBefore(@Param("before") Instant before);
}
