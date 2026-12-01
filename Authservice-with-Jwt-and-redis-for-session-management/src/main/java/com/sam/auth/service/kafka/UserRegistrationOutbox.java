package com.sam.auth.service.kafka;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sam.auth.domain.kafka.UserRegistrationEvent;
import org.springframework.stereotype.Service;
import java.util.UUID;
@Service
public class UserRegistrationOutbox {
  private final ObjectMapper mapper;
  private final OutboxService outbox;

  public UserRegistrationOutbox(ObjectMapper mapper,OutboxService outbox){
    this.mapper=mapper;
    this.outbox=outbox;
  }
  public void enqueue(UserRegistrationEvent event) {
    try {
      outbox.enqueue(event.getEventId(),"user.registered.v1",event.getUserId().toString(),mapper.writeValueAsString(event));
    }
    catch(JsonProcessingException e){
      throw new IllegalStateException("Could not serialize registration event",e);
    }
  }
}
