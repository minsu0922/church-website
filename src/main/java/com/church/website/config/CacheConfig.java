package com.church.website.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.cache.transaction.TransactionAwareCacheManagerProxy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.List;

/**
 * 조회 캐시 설정.
 *
 * <p>교회 위치와 예배 시간표는 {@link PublicFooterAdvice}로 모든 공개 페이지에서 조회하지만
 * 관리자가 저장할 때만 바뀐다. 저장하면 서비스가 캐시를 비우고, 서비스를 거치지 않은
 * DB 직접 수정은 {@link #TTL}이 지나면 반영된다.
 *
 * <p>캐시는 JVM 안에만 있다. 서버를 2대 이상으로 늘리면 Redis 같은 공유 캐시로 바꿔야 한다.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    /** 교회 위치·연락처 — key: "active" */
    public static final String LOCATION = "location";

    /** 예배 시간표 — key: "active" | "byTime" | "primarySunday" */
    public static final String WORSHIP = "worship";

    /** 공개 사이트 상단 메뉴 — key: "public" */
    public static final String MENU = "menu";

    /** 쿼리는 10분에 1번이라 부담이 없고, DB 직접 수정도 10분 안에 보인다. */
    static final Duration TTL = Duration.ofMinutes(10);

    /**
     * 캐시 이름을 고정해, 오타 난 이름으로 새 캐시가 조용히 생기지 않게 한다.
     *
     * <p>TransactionAwareCacheManagerProxy로 감싸 캐시 비우기를 커밋 뒤로 미룬다.
     * 커밋 전에 비우면 그 사이 들어온 조회가 옛 값을 다시 캐시에 넣는다. 롤백하면 비우지 않는다.
     */
    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager caffeine = new CaffeineCacheManager();
        caffeine.setCaffeine(Caffeine.newBuilder().expireAfterWrite(TTL));
        caffeine.setCacheNames(List.of(LOCATION, WORSHIP, MENU));
        return new TransactionAwareCacheManagerProxy(caffeine);
    }
}
