package com.sam.auth.service.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sam.auth.domain.kafka.DeadLetterEventEntity;
import com.sam.auth.repository.kafka.DeadLetterEventRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import java.util.LinkedHashMap;
import java.util.Base64;
import java.util.Map;
@Component
public class DltPersistenceListener {

  private final DeadLetterEventRepository repository;
  private final ObjectMapper mapper;

  @Value("${app.kafka.consumer-name:auth-service}")
  private String consumerName;

  public DltPersistenceListener(DeadLetterEventRepository r, ObjectMapper m){
    repository=r;
    mapper=m;
  }
  @KafkaListener(topics="${app.kafka.dlt-topic}",
          groupId="${app.kafka.dlt-group:${app.kafka.consumer-name:auth-service}-dlt}",
          containerFactory = "dltListenerContainerFactory")
  public void persist(ConsumerRecord<String,String> record) throws Exception {
    Map<String,String> headers=new LinkedHashMap<>();
    record.headers().forEach(h->headers.put(h.key(),Base64.getEncoder().encodeToString(h.value())));
    String json=mapper.writeValueAsString(headers);
    repository.save(new DeadLetterEventEntity(consumerName,record.topic(),record.partition(),record.offset(),record.key(),record.value(),json,"See Kafka DLT exception headers"));
  }
}
