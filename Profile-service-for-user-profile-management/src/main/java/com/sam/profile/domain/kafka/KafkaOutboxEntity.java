package com.sam.profile.domain.kafka;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Table(name="kafka_outbox",
        indexes={
        @Index(name="idx_outbox_ready",
                columnList="status,next_attempt_at,created_at")})
public class KafkaOutboxEntity {
  @Id @Column(name="id", nullable=false)
  private UUID id;
  @Column(name="topic", nullable=false,length=200)
  private String topic;
  @Column(name="message_key",nullable=false,length=200)
  private String messageKey;
  @Column(name="payload",nullable=false,columnDefinition="text")
  private String payload;
  @Column(name="status",nullable=false,length=20)
  private String status;
  @Column(name="attempts",nullable=false)
  private int attempts;
  @Column(name="max_attempts",nullable=false)
  private int maxAttempts;
  @Column(name="created_at",nullable=false)
  private Instant createdAt;
  @Column(name="next_attempt_at",nullable=false)
  private Instant nextAttemptAt;
  @Column(name="lease_until")
  private Instant leaseUntil;
  @Column(name="published_at")
  private Instant publishedAt;
  @Column(name="last_error",columnDefinition="text")
  private String lastError;

  public KafkaOutboxEntity(UUID id,String topic,String messageKey,String payload,int maxAttempts) {
    this.id=id; this.topic=topic; this.messageKey=messageKey; this.payload=payload;
    this.status="PENDING"; this.attempts=0; this.maxAttempts=maxAttempts;
    this.createdAt=Instant.now(); this.nextAttemptAt=this.createdAt;
  }

  public void markPublished(){
    status="PUBLISHED";
    publishedAt=Instant.now();
    leaseUntil=null;
    lastError=null;
  }
  public void markFailed(Throwable ex) {
    attempts++;
    lastError=(ex.getClass().getSimpleName()+": "+String.valueOf(ex.getMessage()));
    if(lastError.length()>4000) lastError=lastError.substring(0,4000);
    leaseUntil=null;
    if(attempts>=maxAttempts) status="EXHAUSTED";
    else {
      status="PENDING";
      long delay=Math.min(300, (long)Math.pow(2, Math.min(attempts,8)));
      nextAttemptAt=Instant.now().plusSeconds(delay);
    }
  }
}
