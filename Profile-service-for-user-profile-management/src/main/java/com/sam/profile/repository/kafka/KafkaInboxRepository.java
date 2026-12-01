package com.sam.profile.repository.kafka;

import com.sam.profile.domain.kafka.KafkaInboxEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.UUID;
public interface KafkaInboxRepository extends JpaRepository<KafkaInboxEntity,UUID> {
  @Modifying
  @Query(value="INSERT INTO kafka_inbox (id, consumer_name, event_id, processed_at) VALUES (:id, :consumerName, :eventId, now()) ON CONFLICT (consumer_name, event_id) DO NOTHING", nativeQuery=true)
  int insertIfAbsent(@Param("id") UUID id,@Param("consumerName") String consumerName,@Param("eventId") UUID eventId);
}
