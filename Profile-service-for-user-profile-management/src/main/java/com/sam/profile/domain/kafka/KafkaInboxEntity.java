package com.sam.profile.domain.kafka;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;
@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name="kafka_inbox",
        uniqueConstraints=@UniqueConstraint(
                name="uk_inbox_consumer_event",
                columnNames={"consumer_name","event_id"}))
public class KafkaInboxEntity {
  @Id
  @Column(name = "id", nullable = false)
  private UUID id;
  @Column(name = "consumer_name", nullable = false, length = 150)
  private String consumerName;
  @Column(name = "event_id", nullable = false)
  private UUID eventId;
  @Column(name = "processed_at", nullable = false)
  private Instant processedAt;

  public KafkaInboxEntity(String consumerName,UUID eventId) {this.id=UUID.randomUUID();this.consumerName=consumerName;this.eventId=eventId;this.processedAt=Instant.now();}

}
