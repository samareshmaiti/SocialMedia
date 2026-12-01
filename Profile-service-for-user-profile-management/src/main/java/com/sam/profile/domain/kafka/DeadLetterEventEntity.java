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
@Table(name="dead_letter_events",
        indexes=@Index(
                name="idx_dlt_received_at",
                columnList="received_at"))
public class DeadLetterEventEntity {
  @Id @Column(name="id",nullable=false)
  private UUID id;
  @Column(name="consumer_name",nullable=false,length=150)
  private String consumerName;
  @Column(name="source_topic",nullable=false,length=200)
  private String sourceTopic;
  @Column(name="source_partition")
  private Integer sourcePartition;
  @Column(name="source_offset")
  private Long sourceOffset;
  @Column(name="message_key",length=500)
  private String messageKey;
  @Column(name="payload",nullable=false,columnDefinition="text")
  private String payload;
  @Column(name="headers_json",columnDefinition="text")
  private String headersJson;
  @Column(name="error_message",columnDefinition="text")
  private String errorMessage;
  @Column(name="received_at",nullable=false)
  private Instant receivedAt;

  public DeadLetterEventEntity(String consumerName,String sourceTopic,Integer partition,Long offset,String key,String payload,String headers,String error) {
    this.id=UUID.randomUUID();this.consumerName=consumerName;this.sourceTopic=sourceTopic;this.sourcePartition=partition;this.sourceOffset=offset;this.messageKey=key;this.payload=payload;this.headersJson=headers;this.errorMessage=error;this.receivedAt=Instant.now();
  }
}
