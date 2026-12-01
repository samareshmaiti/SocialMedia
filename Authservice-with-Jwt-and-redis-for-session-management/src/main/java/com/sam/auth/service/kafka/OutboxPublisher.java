
package com.sam.auth.service.kafka;

import com.sam.auth.domain.kafka.KafkaOutboxEntity;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class OutboxPublisher {

  private final OutboxService outbox;
  private final KafkaTemplate<String, String> kafka;

  @Value("${app.kafka.outbox.batch-size:50}")
  private int batchSize;

  @Value("${app.kafka.outbox.lease-seconds:120}")
  private int leaseSeconds;

  public OutboxPublisher(
          OutboxService outbox,
          KafkaTemplate<String, String> kafka) {
    this.outbox = outbox;
    this.kafka = kafka;
  }

  @Scheduled(fixedDelayString = "${app.kafka.outbox.fixed-delay-ms:5000}")
  public void publishBatch() {

    var events = outbox.claim(batchSize, leaseSeconds);

    if (events.isEmpty()) {
      return;
    }

    log.info("Claimed {} outbox events", events.size());

    for (KafkaOutboxEntity event : events) {
      try {
        ProducerRecord<String, String> record =
                new ProducerRecord<>(
                        event.getTopic(),
                        event.getMessageKey(),
                        event.getPayload()
                );

        record.headers().add(
                "event-id",
                event.getId().toString()
                        .getBytes(StandardCharsets.UTF_8)
        );

        kafka.send(record).get(30, TimeUnit.SECONDS);

        outbox.published(event.getId());

        log.info("Published outbox event: {}", event.getId());

      } catch (Exception ex) {

        log.error(
                "Failed to publish outbox event: {}",
                event.getId(),
                ex
        );

        outbox.failed(event.getId(), ex);
      }
    }
  }

  @Scheduled(cron = "0 0 * * * *")
  public void purgePublished() {

    outbox.purgePublishedBefore(
            Instant.now().minus(Duration.ofDays(7))
    );
  }
}
