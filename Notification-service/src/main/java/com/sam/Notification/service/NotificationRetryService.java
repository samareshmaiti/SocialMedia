
package com.sam.Notification.service;

import com.sam.Notification.domin.NotificationDelivery;
import com.sam.Notification.utility.DeliveryFailureType;
import com.sam.Notification.utility.DeliveryStatus;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class NotificationRetryService {

    @Value("${notification.delivery.max-attempts:3}")
    private int maxAttempts;

    @Value("${notification.delivery.initial-delay-seconds:60}")
    private long initialDelaySeconds;

    @Value("${notification.delivery.max-delay-seconds:3600}")
    private long maxDelaySeconds;

    /**
     * Updates the delivery after a failed attempt.
     *
     * A transient failure is retried while attempts remain.
     * Permanent failures are marked FAILED immediately.
     */
    public void handleFailure(
            NotificationDelivery delivery,
            DeliveryFailureType failureType,
            String failureReason
    ) {

        delivery.setFailureReason(limitFailureReason(failureReason));
        delivery.setLockedUntil(null);
        delivery.setProcessingStartedAt(null);

        if (failureType == DeliveryFailureType.PERMANENT
                || delivery.getAttemptCount() >= maxAttempts) {

            delivery.setStatus(DeliveryStatus.FAILED);
            delivery.setNextRetryAt(null);
            return;
        }

        delivery.setStatus(DeliveryStatus.RETRYING);

        long delaySeconds = calculateDelay(
                delivery.getAttemptCount()
        );

        delivery.setNextRetryAt(
                Instant.now().plusSeconds(delaySeconds)
        );
    }

    /**
     * Exponential backoff:
     *
     * Attempt 1 -> 60 seconds
     * Attempt 2 -> 120 seconds
     * Attempt 3 -> 240 seconds
     *
     * The delay is capped at maxDelaySeconds.
     */
    private long calculateDelay(int attemptCount) {

        int exponent = Math.max(0, attemptCount - 1);

        // Avoid overflow for unusually large attempt counts.
        if (exponent >= 62) {
            return maxDelaySeconds;
        }

        long multiplier = 1L << exponent;

        long delay;

        try {
            delay = Math.multiplyExact(
                    initialDelaySeconds,
                    multiplier
            );
        } catch (ArithmeticException exception) {
            delay = maxDelaySeconds;
        }

        return Math.min(delay, maxDelaySeconds);
    }

    private String limitFailureReason(String reason) {

        if (reason == null || reason.isBlank()) {
            return "Unknown delivery failure";
        }

        // Avoid storing excessively large exception messages.
        return reason.length() > 1900
                ? reason.substring(0, 1900)
                : reason;
    }
    public RetryResult calculateRetry(
            NotificationDelivery delivery,
            DeliveryFailureType failureType,
            String reason
    ) {
        Instant now = Instant.now();

        String safeReason = reason == null ? "Unknown error" : reason;
        if (safeReason.length() > 1000) {
            safeReason = safeReason.substring(0, 1000);
        }

        boolean permanent = failureType == DeliveryFailureType.PERMANENT;
        boolean maxAttemptsReached = delivery.getAttemptCount() >= maxAttempts;

        if (permanent || maxAttemptsReached) {
            return new RetryResult(
                    DeliveryStatus.FAILED,
                    safeReason,
                    null,
                    now
            );
        }

        long delay = (long) (initialDelaySeconds
                * Math.pow(2, Math.max(0, delivery.getAttemptCount() - 1)));

        delay = Math.min(delay, maxDelaySeconds);

        return new RetryResult(
                DeliveryStatus.RETRYING,
                safeReason,
                now.plusSeconds(delay),
                now
        );
    }

    public record RetryResult(
            DeliveryStatus status,
            String reason,
            Instant nextRetryAt,
            Instant now
    ) {}
}
