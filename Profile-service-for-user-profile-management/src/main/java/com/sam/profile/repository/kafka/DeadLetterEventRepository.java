package com.sam.profile.repository.kafka;

import com.sam.profile.domain.kafka.DeadLetterEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface DeadLetterEventRepository extends JpaRepository<DeadLetterEventEntity,UUID> {}
