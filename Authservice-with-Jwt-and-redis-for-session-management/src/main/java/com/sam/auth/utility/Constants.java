package com.sam.auth.utility;

public class Constants {
    public static final String token_type_claim="token_type";
    public static final String token_type_access="access";
    public static final String token_type_refresh="refresh";
    // Returns:
    // { "NOT_FOUND" }
    // { "OK", username, sessionId }
    // { "ALREADY_USED", username, sessionId, usedAtMillis }

        public static final String CONSUME_REFRESH_LUA = """
        local tokenKey = KEYS[1]
        local now = ARGV[1]

        -- Check if refresh token exists
        if redis.call('EXISTS', tokenKey) == 0 then
            return {'NOT_FOUND'}
        end

        -- Get refresh token metadata
        local username = redis.call('HGET', tokenKey, 'username')
        local sessionId = redis.call('HGET', tokenKey, 'sessionId')
        local used = redis.call('HGET', tokenKey, 'used')
        local usedAt = redis.call('HGET', tokenKey, 'usedAt')

        -- Check required metadata
        if not username or not sessionId then
            return {'NOT_FOUND'}
        end

        -- Check if token was already used
        if used == 'true' then
            return {
                'ALREADY_USED',
                username,
                sessionId,
                usedAt or '0'
            }
        end

        -- Reject unexpected state
        if used ~= 'false' then
            return {'NOT_FOUND'}
        end

        -- Mark token as consumed
        redis.call(
            'HSET',
            tokenKey,
            'used', 'true',
            'usedAt', now
        )

        -- Return successful result
        return {
            'OK',
            username,
            sessionId
        }
        """;



}
