package com.dimension.square.util;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.concurrent.TimeUnit;

/**
 * Redis 工具类
 * <p>
 * 降级策略：Redis 不可用时（如未启动），操作失败后 30s 内不再尝试，
 * 直接返回 null/false，避免每次请求都等 3s 超时。
 * 调用方（如 ProductServiceImpl/ActivityServiceImpl）的 try-catch 降级仍保留作为双保险。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisUtil {

    private final RedisTemplate<String, Object> redisTemplate;

    /** Redis 可用性标志：false 时 30s 内不再尝试连接 */
    private volatile boolean available = true;
    /** 下次允许重试的时间戳（ms） */
    private volatile long retryAt = 0;
    private static final long RETRY_INTERVAL_MS = 30000;

    /** 检查 Redis 是否可用（不可用时 30s 内直接返回 false，不再尝试） */
    private boolean isAvailable() {
        if (available) return true;
        if (System.currentTimeMillis() > retryAt) {
            available = true; // 尝试恢复
            return true;
        }
        return false;
    }

    /** 标记 Redis 不可用，30s 后允许重试 */
    private void markUnavailable(Exception e) {
        if (available) {
            available = false;
            retryAt = System.currentTimeMillis() + RETRY_INTERVAL_MS;
            log.warn("Redis 不可用，30s 内降级到数据库直查。原因：{}", e.getMessage());
        }
    }

    public void set(String key, Object value) {
        if (!isAvailable()) return;
        try {
            redisTemplate.opsForValue().set(key, value);
        } catch (Exception e) {
            markUnavailable(e);
        }
    }

    public void set(String key, Object value, long timeout, TimeUnit unit) {
        if (!isAvailable()) return;
        try {
            redisTemplate.opsForValue().set(key, value, timeout, unit);
        } catch (Exception e) {
            markUnavailable(e);
        }
    }

    public Object get(String key) {
        if (!isAvailable()) return null;
        try {
            return redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            markUnavailable(e);
            return null;
        }
    }

    public Boolean delete(String key) {
        if (!isAvailable()) return false;
        try {
            return redisTemplate.delete(key);
        } catch (Exception e) {
            markUnavailable(e);
            return false;
        }
    }

    public Long delete(Collection<String> keys) {
        if (!isAvailable()) return 0L;
        try {
            return redisTemplate.delete(keys);
        } catch (Exception e) {
            markUnavailable(e);
            return 0L;
        }
    }

    public Boolean hasKey(String key) {
        if (!isAvailable()) return false;
        try {
            return redisTemplate.hasKey(key);
        } catch (Exception e) {
            markUnavailable(e);
            return false;
        }
    }

    public java.util.Set<String> keys(String pattern) {
        if (!isAvailable()) return java.util.Collections.emptySet();
        try {
            return redisTemplate.keys(pattern);
        } catch (Exception e) {
            markUnavailable(e);
            return java.util.Collections.emptySet();
        }
    }

    public Boolean expire(String key, long timeout, TimeUnit unit) {
        if (!isAvailable()) return false;
        try {
            return redisTemplate.expire(key, timeout, unit);
        } catch (Exception e) {
            markUnavailable(e);
            return false;
        }
    }

    public Long getExpire(String key, TimeUnit unit) {
        if (!isAvailable()) return -2L;
        try {
            return redisTemplate.getExpire(key, unit);
        } catch (Exception e) {
            markUnavailable(e);
            return -2L;
        }
    }

    public void hSet(String key, String hashKey, Object value) {
        if (!isAvailable()) return;
        try {
            redisTemplate.opsForHash().put(key, hashKey, value);
        } catch (Exception e) {
            markUnavailable(e);
        }
    }

    public Object hGet(String key, String hashKey) {
        if (!isAvailable()) return null;
        try {
            return redisTemplate.opsForHash().get(key, hashKey);
        } catch (Exception e) {
            markUnavailable(e);
            return null;
        }
    }

    public Long hDelete(String key, Object... hashKeys) {
        if (!isAvailable()) return 0L;
        try {
            return redisTemplate.opsForHash().delete(key, hashKeys);
        } catch (Exception e) {
            markUnavailable(e);
            return 0L;
        }
    }

    public Boolean hHasKey(String key, String hashKey) {
        if (!isAvailable()) return false;
        try {
            return redisTemplate.opsForHash().hasKey(key, hashKey);
        } catch (Exception e) {
            markUnavailable(e);
            return false;
        }
    }

    public Long incr(String key) {
        if (!isAvailable()) return null;
        try {
            return redisTemplate.opsForValue().increment(key);
        } catch (Exception e) {
            markUnavailable(e);
            return null;
        }
    }

    public Long incr(String key, long delta) {
        if (!isAvailable()) return null;
        try {
            return redisTemplate.opsForValue().increment(key, delta);
        } catch (Exception e) {
            markUnavailable(e);
            return null;
        }
    }

    public Long lPush(String key, Object value) {
        if (!isAvailable()) return 0L;
        try {
            return redisTemplate.opsForList().leftPush(key, value);
        } catch (Exception e) {
            markUnavailable(e);
            return 0L;
        }
    }

    public Long rPush(String key, Object value) {
        if (!isAvailable()) return 0L;
        try {
            return redisTemplate.opsForList().rightPush(key, value);
        } catch (Exception e) {
            markUnavailable(e);
            return 0L;
        }
    }

    public Object lPop(String key) {
        if (!isAvailable()) return null;
        try {
            return redisTemplate.opsForList().leftPop(key);
        } catch (Exception e) {
            markUnavailable(e);
            return null;
        }
    }

    public Object rPop(String key) {
        if (!isAvailable()) return null;
        try {
            return redisTemplate.opsForList().rightPop(key);
        } catch (Exception e) {
            markUnavailable(e);
            return null;
        }
    }

    // ============ ZSET 操作（用于足迹等去重 + 时间排序场景）============

    public Boolean zAdd(String key, Object value, double score) {
        if (!isAvailable()) return false;
        try {
            return redisTemplate.opsForZSet().add(key, value, score);
        } catch (Exception e) {
            markUnavailable(e);
            return false;
        }
    }

    public java.util.Set<Object> zRevRange(String key, long start, long end) {
        if (!isAvailable()) return java.util.Collections.emptySet();
        try {
            return redisTemplate.opsForZSet().reverseRange(key, start, end);
        } catch (Exception e) {
            markUnavailable(e);
            return java.util.Collections.emptySet();
        }
    }

    @SuppressWarnings("unchecked")
    public java.util.Set<org.springframework.data.redis.core.ZSetOperations.TypedTuple<Object>> zRevRangeWithScores(String key, long start, long end) {
        if (!isAvailable()) return java.util.Collections.emptySet();
        try {
            return (java.util.Set<org.springframework.data.redis.core.ZSetOperations.TypedTuple<Object>>) (java.util.Set<?>) redisTemplate.opsForZSet().reverseRangeWithScores(key, start, end);
        } catch (Exception e) {
            markUnavailable(e);
            return java.util.Collections.emptySet();
        }
    }

    public Long zCard(String key) {
        if (!isAvailable()) return 0L;
        try {
            return redisTemplate.opsForZSet().zCard(key);
        } catch (Exception e) {
            markUnavailable(e);
            return 0L;
        }
    }

    public Long zRemoveRange(String key, long start, long end) {
        if (!isAvailable()) return 0L;
        try {
            return redisTemplate.opsForZSet().removeRange(key, start, end);
        } catch (Exception e) {
            markUnavailable(e);
            return 0L;
        }
    }

    public Long zRemoveRangeByScore(String key, double min, double max) {
        if (!isAvailable()) return 0L;
        try {
            return redisTemplate.opsForZSet().removeRangeByScore(key, min, max);
        } catch (Exception e) {
            markUnavailable(e);
            return 0L;
        }
    }

}
