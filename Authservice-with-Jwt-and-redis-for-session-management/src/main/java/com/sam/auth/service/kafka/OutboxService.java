package com.sam.auth.service.kafka;

import com.sam.auth.domain.kafka.KafkaOutboxEntity;
import com.sam.auth.repository.kafka.KafkaOutboxRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
@Service
public class OutboxService {
  private final KafkaOutboxRepository repository;

  public OutboxService(KafkaOutboxRepository repository){
    this.repository=repository;
  }
  @Transactional(propagation = Propagation.MANDATORY)
  public void enqueue(UUID eventId,String topic,String key,String json) {
    repository.save(new KafkaOutboxEntity(eventId,topic,key,json,12));
  }
  @Transactional
  public List<KafkaOutboxEntity> claim(int batchSize, int leaseSeconds) {
    return repository.claimBatch(batchSize,leaseSeconds);
  }
  @Transactional
  public void published(UUID id) {
    KafkaOutboxEntity e=repository.findById(id).orElseThrow();e.markPublished();
  }
  @Transactional
  public void failed(UUID id,Throwable error) {
    KafkaOutboxEntity e=repository.findById(id).orElseThrow();e.markFailed(error);
  }
  @Transactional
 public int purgePublishedBefore(Instant before) {
        return repository.purgePublishedBefore(before);
      }
}
