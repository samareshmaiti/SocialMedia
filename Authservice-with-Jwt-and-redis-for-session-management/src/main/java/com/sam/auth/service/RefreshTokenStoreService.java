
package com.sam.auth.service;

import com.sam.auth.utility.Constants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class RefreshTokenStoreService {

    private static final String REFRESH_TOKEN_KEY_PREFIX = "auth:refresh-token:";
    private static final String SESSION_TOKEN_INDEX_PREFIX = "auth:session:refresh-tokens:";
    private static final String USER_TOKEN_INDEX_PREFIX = "auth:user:refresh-tokens:";
    private static final String REVOKED_ACCESS_TOKEN_PREFIX = "auth:revoked:access-token:";

    private static final String USERNAME_FIELD = "username";
    private static final String SESSION_ID_FIELD = "sessionId";
    private static final String USED_FIELD = "used";
    private static final String USED_AT_FIELD = "usedAt";

    private static final String FALSE = "false";
    private static final String TRUE = "true";
    private static final String ZERO = "0";

    private static final Duration ROTATION_GRACE_PERIOD = Duration.ofSeconds(10);
    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<List> consumeRefreshTokenScript;

    public RefreshTokenStoreService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.consumeRefreshTokenScript = new DefaultRedisScript<>();
        this.consumeRefreshTokenScript.setScriptText(Constants.CONSUME_REFRESH_LUA);
        this.consumeRefreshTokenScript.setResultType(List.class);
    }
    
    // Refresh Token Consumption Result
    public sealed interface ConsumeResult permits ConsumeResult.NotFound, ConsumeResult.Valid, ConsumeResult.Reused {

        record NotFound() implements ConsumeResult { }
        record Valid(String username, String sessionId) implements ConsumeResult { }
        record Reused(String username, String sessionId, Instant usedAt) implements ConsumeResult {

            public boolean isWithinGraceWindow(Instant now) {
                if (usedAt == null || now == null) {
                    return false;
                }
                Duration elapsed = Duration.between(usedAt, now);
                return !elapsed.isNegative() && elapsed.compareTo(ROTATION_GRACE_PERIOD) <= 0;
            }
        }
    }
    // Save Refresh Token
    public void saveRefreshToken(String refreshTokenId, String username, String sessionId, Duration ttl) {

        validateRequired(refreshTokenId, "refreshTokenId");
        validateRequired(username, "username");
        validateRequired(sessionId, "sessionId");
        if (ttl == null || ttl.isNegative() || ttl.isZero()) {
            throw new IllegalArgumentException("Refresh token TTL must be positive");
        }

        String refreshTokenKey = getRefreshTokenKey(refreshTokenId);
        String sessionIndexKey = getSessionTokenIndexKey(sessionId);
        String userIndexKey = getUserTokenIndexKey(username);
        Map<String, String> tokenMetadata = Map.of(
                USERNAME_FIELD, username,
                SESSION_ID_FIELD, sessionId,
                USED_FIELD, FALSE,
                USED_AT_FIELD, ZERO
        );

        redisTemplate.opsForHash().putAll(refreshTokenKey, tokenMetadata);
        redisTemplate.expire(refreshTokenKey, ttl);
        redisTemplate.opsForSet().add(sessionIndexKey, refreshTokenId);
        redisTemplate.opsForSet().add(userIndexKey, refreshTokenId);

        ensureMinimumTtl(sessionIndexKey, ttl);
        ensureMinimumTtl(userIndexKey, ttl);
        log.debug("Refresh token stored for session {}", sessionId);
    }

    
    // Consume Refresh Token During Rotation
    @SuppressWarnings("unchecked")
    public ConsumeResult consumeForRotation(String refreshTokenId) {
        validateRequired(refreshTokenId, "refreshTokenId");
        String refreshTokenKey = getRefreshTokenKey(refreshTokenId);
        List<?> result = redisTemplate.execute(consumeRefreshTokenScript, List.of(refreshTokenKey),
                String.valueOf(Instant.now().toEpochMilli())
        );

        if (result == null || result.isEmpty()) {
            return new ConsumeResult.NotFound();
        }

        String status = String.valueOf(result.get(0));
        return switch (status) {
            case "OK" -> new ConsumeResult.Valid(
                    getResultValue(result, 1),
                    getResultValue(result, 2)
            );
            case "ALREADY_USED" -> {
                String username = getResultValue(result, 1);
                String sessionId = getResultValue(result, 2);
                Instant usedAt = parseUsedAt(result, 3);
                yield new ConsumeResult.Reused(username, sessionId, usedAt);
            }
            default -> {
                log.warn("Unexpected refresh token consumption status: {}", status);
                yield new ConsumeResult.NotFound();
            }
        };
    }
    // Invalidate Individual Refresh Token
    public void invalidateRefreshToken(String refreshTokenId) {
        if (isBlank(refreshTokenId)) {
            return;
        }

        String refreshTokenKey = getRefreshTokenKey(refreshTokenId);
        Map<Object, Object> metadata = redisTemplate.opsForHash().entries(refreshTokenKey);
        redisTemplate.delete(refreshTokenKey);
        if (metadata.isEmpty()) {
            return;
        }
        String username = getMetadataValue(metadata, USERNAME_FIELD);
        String sessionId = getMetadataValue(metadata, SESSION_ID_FIELD);
        if (!isBlank(sessionId)) {
            redisTemplate.opsForSet().remove(getSessionTokenIndexKey(sessionId), refreshTokenId);
        }
        if (!isBlank(username)) {
            redisTemplate.opsForSet().remove(getUserTokenIndexKey(username), refreshTokenId);
        }
        log.debug("Refresh token invalidated");
    }
    // Revoke All Tokens For A Session
    public void revokeSession(String sessionId) {
        if (isBlank(sessionId)) {
            return;
        }
        String sessionIndexKey = getSessionTokenIndexKey(sessionId);
        Set<String> refreshTokenIds = redisTemplate.opsForSet().members(sessionIndexKey);

        deleteTokenSetAndEntries(sessionIndexKey, refreshTokenIds);
        log.info("Refresh tokens revoked for session {}", sessionId);
    }
    // Revoke All Tokens For A User
    public void revokeAllForUser(String username) {

        if (isBlank(username)) {
            return;
        }
        String userIndexKey = getUserTokenIndexKey(username);
        Set<String> refreshTokenIds = redisTemplate.opsForSet().members(userIndexKey);
        deleteTokenSetAndEntries(userIndexKey, refreshTokenIds);
        log.info("All refresh tokens revoked for user");
    }
    // Access Token Revocation
    public void revokeAccessToken(String accessTokenId, Instant expiresAt) {
        if (isBlank(accessTokenId) || expiresAt == null) {
            return;
        }
        Duration remainingTtl = Duration.between(Instant.now(), expiresAt);
        if (remainingTtl.isNegative() || remainingTtl.isZero()) {
            return;
        }
        redisTemplate.opsForValue().set(getRevokedAccessTokenKey(accessTokenId), TRUE, remainingTtl);
        log.debug("Access token revoked");
    }

    public boolean isAccessTokenRevoked(String accessTokenId) {
        // Fail closed for an invalid or missing token identifier.
        if (isBlank(accessTokenId)) {
            return true;
        }
        return Boolean.TRUE.equals(redisTemplate.hasKey(getRevokedAccessTokenKey(accessTokenId)));
    }
    // Internal Token Cleanup
    private void deleteTokenSetAndEntries(String indexKey, Set<String> refreshTokenIds) {

        List<String> keysToDelete = new ArrayList<>();
        if (refreshTokenIds != null && !refreshTokenIds.isEmpty()) {
            for (String refreshTokenId : refreshTokenIds) {
                String refreshTokenKey = getRefreshTokenKey(refreshTokenId);

                Map<Object, Object> metadata = redisTemplate.opsForHash().entries(refreshTokenKey);
                String username = getMetadataValue(metadata, USERNAME_FIELD);
                String sessionId = getMetadataValue(metadata, SESSION_ID_FIELD);
                keysToDelete.add(refreshTokenKey);
                if (!isBlank(username)) {
                    redisTemplate.opsForSet().remove(getUserTokenIndexKey(username), refreshTokenId);
                }
                if (!isBlank(sessionId)) {redisTemplate.opsForSet().remove(getSessionTokenIndexKey(sessionId), refreshTokenId);
                }
            }
        }
        keysToDelete.add(indexKey);
        redisTemplate.delete(keysToDelete);
    }
// Redis Key Generation
     private String getRefreshTokenKey(String refreshTokenId) {
        return REFRESH_TOKEN_KEY_PREFIX + sha256(refreshTokenId);
    }

    private String getSessionTokenIndexKey(String sessionId) {
        return SESSION_TOKEN_INDEX_PREFIX + sha256(sessionId);
    }

    private String getUserTokenIndexKey(String username) {
        return USER_TOKEN_INDEX_PREFIX + sha256(username);
    }

    private String getRevokedAccessTokenKey(String accessTokenId) {
        return REVOKED_ACCESS_TOKEN_PREFIX + sha256(accessTokenId);
    }
// TTL Management
  private void ensureMinimumTtl(String redisKey, Duration requiredTtl) {

        Long existingTtl = redisTemplate.getExpire(redisKey, TimeUnit.MILLISECONDS);
        long requiredMillis = requiredTtl.toMillis();
        if (existingTtl == null || existingTtl < requiredMillis) {
            redisTemplate.expire(redisKey, requiredTtl);
        }
    }
    // Utility Methods
    private String getResultValue(List<?> result, int index) {

        if (result.size() <= index || result.get(index) == null) {
            return "";
        }
        return String.valueOf(result.get(index));
    }

    private Instant parseUsedAt(List<?> result, int index) {

        if (result.size() <= index || result.get(index) == null) {
            return null;
        }
        try {
            long usedAtMillis = Long.parseLong(String.valueOf(result.get(index)));
            return usedAtMillis > 0 ? Instant.ofEpochMilli(usedAtMillis) : null;

        } catch (NumberFormatException exception) {
            log.warn("Invalid refresh token usedAt timestamp");
            return null;
        }
    }

    private String getMetadataValue(Map<Object, Object> metadata, String field) {

        Object value = metadata.get(field);
        return value == null ? null : String.valueOf(value);
    }

    private void validateRequired(String value, String fieldName) {
        if (isBlank(value)) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String sha256(String value) {
        try {

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException("SHA-256 algorithm is unavailable", exception);
        }
    }
}
