package com.church.website.service;

import com.church.website.config.CacheConfig;
import com.church.website.entity.WorshipSchedule;
import com.church.website.repository.WorshipScheduleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

/**
 * 예배 시간표 조회 캐시 동작 검증.
 *
 * <p>리포지토리를 목(mock)으로 바꾸고 <b>실제 호출 횟수를 세는 방식</b>으로 검증한다.
 * "캐시를 붙였다"가 아니라 "DB 조회가 실제로 줄었다"를 확인하는 것이 목적이다.
 *
 * <p>검증 대상:
 * <ul>
 *   <li>같은 조회를 반복해도 DB 조회는 1회</li>
 *   <li>메인 화면(시간순 목록) + footer(대표 주일예배)를 함께 렌더링할 때,
 *       첫 요청 이후에는 DB 조회가 발생하지 않음</li>
 *   <li>관리자가 예배 정보를 수정하면 캐시가 비워져 다음 조회에서 최신 값을 가져옴</li>
 * </ul>
 */
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("예배 시간표 조회 캐시 테스트")
class WorshipScheduleServiceCacheTest {

    @Autowired
    private WorshipScheduleService worshipScheduleService;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @MockitoBean
    private WorshipScheduleRepository worshipScheduleRepository;

    private WorshipSchedule sunday;

    @BeforeEach
    void setUp() {
        // 테스트 간 캐시가 새는 것을 막는다 — 캐시 테스트에서 가장 흔한 실패 원인
        Cache cache = cacheManager.getCache(CacheConfig.WORSHIP);
        if (cache != null) cache.clear();
        reset(worshipScheduleRepository);

        sunday = new WorshipSchedule();
        sunday.setId(1L);
        sunday.setName("주일 1부 예배");
        sunday.setCategory("SUNDAY");
        sunday.setServiceTime("9:00");
        sunday.setDisplayOrder(0);
        sunday.setIsActive(true);

        given(worshipScheduleRepository.findByIsActiveTrueOrderByDisplayOrderAsc())
                .willReturn(List.of(sunday));
    }

    @Test
    @DisplayName("같은 목록을 세 번 조회해도 DB 조회는 1회만 발생한다")
    void repeatedReadHitsDatabaseOnce() {
        worshipScheduleService.getActiveSortedByTime();
        worshipScheduleService.getActiveSortedByTime();
        List<WorshipSchedule> third = worshipScheduleService.getActiveSortedByTime();

        assertThat(third).hasSize(1);
        verify(worshipScheduleRepository, times(1)).findByIsActiveTrueOrderByDisplayOrderAsc();
    }

    @Test
    @DisplayName("메인 화면 + footer를 두 번 렌더링해도 DB 조회는 총 2회에 그친다")
    void mainPageAndFooterShareCacheAcrossRequests() {
        // 1번째 요청 — 캐시가 비어 있어 키(byTime, primarySunday)마다 1회씩 조회
        worshipScheduleService.getActiveSortedByTime();
        worshipScheduleService.getPrimarySunday();

        // 2번째 요청 — 모두 캐시에서 반환되어야 하므로 추가 조회가 없어야 한다
        worshipScheduleService.getActiveSortedByTime();
        Optional<WorshipSchedule> footer = worshipScheduleService.getPrimarySunday();

        assertThat(footer).isPresent();
        verify(worshipScheduleRepository, times(2)).findByIsActiveTrueOrderByDisplayOrderAsc();
    }

    @Test
    @DisplayName("예배 정보를 수정하면 캐시가 비워져 다음 조회에서 DB를 다시 읽는다")
    void updateEvictsCache() {
        given(worshipScheduleRepository.findById(1L)).willReturn(Optional.of(sunday));
        given(worshipScheduleRepository.save(any(WorshipSchedule.class))).willReturn(sunday);

        worshipScheduleService.getActiveSortedByTime();
        verify(worshipScheduleRepository, times(1)).findByIsActiveTrueOrderByDisplayOrderAsc();

        WorshipSchedule changed = new WorshipSchedule();
        changed.setName("주일 1부 예배");
        changed.setCategory("SUNDAY");
        changed.setServiceTime("10:00");   // 시간 변경
        changed.setIsActive(true);
        worshipScheduleService.update(1L, changed);

        worshipScheduleService.getActiveSortedByTime();
        verify(worshipScheduleRepository, times(2)).findByIsActiveTrueOrderByDisplayOrderAsc();
    }

    @Test
    @DisplayName("캐시는 커밋 전에는 남아 있고, 커밋 뒤에 비워진다")
    void evictsOnlyAfterCommit() {
        given(worshipScheduleRepository.findById(1L)).willReturn(Optional.of(sunday));
        given(worshipScheduleRepository.save(any(WorshipSchedule.class))).willReturn(sunday);
        Cache cache = cacheManager.getCache(CacheConfig.WORSHIP);
        worshipScheduleService.getActive();

        transactionTemplate.executeWithoutResult(status -> {
            worshipScheduleService.update(1L, sunday);
            // 커밋 전 — 다른 요청이 옛 값을 다시 넣는 틈을 막으려고 아직 비우지 않는다
            assertThat(cache.get("active")).isNotNull();
        });

        assertThat(cache.get("active")).isNull();
    }

    @Test
    @DisplayName("트랜잭션이 롤백되면 캐시를 비우지 않는다")
    void keepsCacheOnRollback() {
        given(worshipScheduleRepository.findById(1L)).willReturn(Optional.of(sunday));
        given(worshipScheduleRepository.save(any(WorshipSchedule.class))).willReturn(sunday);
        Cache cache = cacheManager.getCache(CacheConfig.WORSHIP);
        worshipScheduleService.getActive();

        transactionTemplate.executeWithoutResult(status -> {
            worshipScheduleService.update(1L, sunday);
            status.setRollbackOnly();
        });

        assertThat(cache.get("active")).isNotNull();
    }

    @Test
    @DisplayName("캐시는 10분 뒤 만료되도록 설정돼 있다")
    void cacheExpiresAfterTenMinutes() {
        for (String name : List.of(CacheConfig.WORSHIP, CacheConfig.LOCATION)) {
            Object nativeCache = cacheManager.getCache(name).getNativeCache();
            assertThat(nativeCache).isInstanceOf(com.github.benmanes.caffeine.cache.Cache.class);

            var policy = ((com.github.benmanes.caffeine.cache.Cache<?, ?>) nativeCache)
                    .policy().expireAfterWrite();
            assertThat(policy).isPresent();
            assertThat(policy.get().getExpiresAfter()).isEqualTo(Duration.ofMinutes(10));
        }
    }

    @Test
    @DisplayName("캐시한 목록은 수정할 수 없다")
    void cachedListsAreUnmodifiable() {
        // 리포지토리가 수정 가능한 목록을 돌려줘도 캐시에는 수정 불가 목록이 들어가야 한다
        given(worshipScheduleRepository.findByIsActiveTrueOrderByDisplayOrderAsc())
                .willReturn(new ArrayList<>(List.of(sunday)));

        List<WorshipSchedule> active = worshipScheduleService.getActive();
        List<WorshipSchedule> byTime = worshipScheduleService.getActiveSortedByTime();

        assertThatThrownBy(() -> active.add(sunday)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> byTime.add(sunday)).isInstanceOf(UnsupportedOperationException.class);
    }
}
