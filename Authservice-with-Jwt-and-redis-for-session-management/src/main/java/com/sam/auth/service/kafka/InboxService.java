package com.sam.auth.service.kafka;

import com.sam.auth.repository.kafka.KafkaInboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
@Service public class InboxService {
  private final KafkaInboxRepository repository;
  public InboxService(KafkaInboxRepository repository){
    this.repository=repository;
  }
  @Transactional
  public boolean markIfNew(String consumerName,UUID eventId) {
    return repository.insertIfAbsent(UUID.randomUUID(),consumerName,eventId)>0;
  }
}
