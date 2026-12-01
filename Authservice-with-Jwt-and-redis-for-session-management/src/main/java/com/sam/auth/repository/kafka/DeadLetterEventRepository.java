package com.sam.auth.repository.kafka;

import com.sam.auth.domain.kafka.DeadLetterEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface DeadLetterEventRepository extends JpaRepository<DeadLetterEventEntity,UUID> {}
