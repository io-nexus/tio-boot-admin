package nexus.io.tio.boot.admin.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nexus.io.redis.RedisDb;
import nexus.io.tio.boot.extension.redis.RedisConfig;

public class TioAdminRedisDbConfiguration {
  private final Logger log = LoggerFactory.getLogger(this.getClass());

  public void config() {
    RedisDb cache = RedisConfig.start();
    if (cache != null) {
      try {
        cache.call(jedis -> jedis.ping());
      } catch (RuntimeException e) {
        log.error("Redis connection check failed", e);
      }
    }
  }
}
