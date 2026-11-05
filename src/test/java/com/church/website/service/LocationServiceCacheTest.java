package com.church.website.service;

import com.church.website.config.CacheConfig;
import com.church.website.entity.Location;
import com.church.website.repository.LocationRepository;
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

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("교회 위치 정보 조회 캐시 테스트")
class LocationServiceCacheTest {

    @Autowired
    private LocationService locationService;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @MockitoBean
    private LocationRepository locationRepository;

    private Location location;

    @BeforeEach
    void setUp() {
        Cache cache = cacheManager.getCache(CacheConfig.LOCATION);
        if (cache != null) cache.clear();
        reset(locationRepository);

        location = new Location();
        location.setId(1L);
        location.setChurchName("샘물교회");
        location.setAddress("서울시");
        location.setIsActive(true);

        given(locationRepository.findFirstByIsActiveTrueOrderByIdDesc()).willReturn(Optional.of(location));
        given(locationRepository.save(any(Location.class))).willAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("같은 위치 정보를 세 번 조회해도 DB 조회는 1회만 발생한다")
    void repeatedReadHitsDatabaseOnce() {
        locationService.getActiveLocation();
        locationService.getActiveLocation();
        Optional<Location> third = locationService.getActiveLocation();

        assertThat(third).isPresent();
        verify(locationRepository, times(1)).findFirstByIsActiveTrueOrderByIdDesc();
    }

    @Test
    @DisplayName("저장하면 커밋 뒤에 캐시가 비워져 다음 조회에서 DB를 다시 읽는다")
    void saveEvictsAfterCommit() {
        Cache cache = cacheManager.getCache(CacheConfig.LOCATION);
        locationService.getActiveLocation();

        transactionTemplate.executeWithoutResult(status -> {
            locationService.save(location);
            assertThat(cache.get("active")).isNotNull();
        });
        assertThat(cache.get("active")).isNull();

        locationService.getActiveLocation();
        // 조회 2회 + save() 안에서 기존 레코드를 찾는 1회
        verify(locationRepository, times(3)).findFirstByIsActiveTrueOrderByIdDesc();
    }
}
