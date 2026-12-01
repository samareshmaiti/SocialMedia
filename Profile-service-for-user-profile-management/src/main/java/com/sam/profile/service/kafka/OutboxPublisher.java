package com.sam.profile.service.kafka;


import com.sam.profile.domain.kafka.KafkaOutboxEntity;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
@Component
public class OutboxPublisher {
  private final OutboxService outbox;
  private final KafkaTemplate<String,String> kafka;

  public OutboxPublisher(OutboxService outbox,KafkaTemplate<String,String> kafka)
  {
    this.outbox=outbox;
    this.kafka=kafka;
  }
  @Scheduled(fixedDelayString="${app.kafka.outbox.fixed-delay-ms:1000}")
  public void publishBatch() {
    for(KafkaOutboxEntity e:outbox.claim(50,120)) {
      try {
        ProducerRecord<String,String> record=new ProducerRecord<>(e.getTopic(),e.getMessageKey(),e.getPayload());
        record.headers().add("event-id",e.getId().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        kafka.send(record).get(30,TimeUnit.SECONDS);
        outbox.published(e.getId());
      } catch(Exception ex) { outbox.failed(e.getId(),ex); }
    }
  }

  /** Hourly cleanup so the outbox table does not grow forever. */
  @Scheduled(cron="0 0 * * * *")
  public void purgePublished() {
    outbox.purgePublishedBefore(Instant.now().minus(Duration.ofDays(7)));
  }
}
