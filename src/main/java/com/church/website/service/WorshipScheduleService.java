package com.church.website.service;

import com.church.website.config.CacheConfig;
import com.church.website.entity.WorshipSchedule;
import com.church.website.exception.EntityNotFoundException;
import com.church.website.repository.WorshipScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 예배 시간표 비즈니스 로직 서비스.
 *
 * <p><b>조회 캐시 적용</b><br>
 * 예배 시간표는 관리자가 수정할 때만 바뀌는데도, 메인 화면({@link #getActiveSortedByTime()})과
 * 공개 페이지 footer({@link #getPrimarySunday()})가 각각 조회해
 * <b>한 화면에서 같은 테이블에 SELECT가 두 번</b> 나갔다.
 *
 * <p><b>자기 호출 문제</b><br>
 * Spring 캐시는 프록시 기반이라 같은 빈 안에서의 호출(self-invocation)에는 적용되지 않는다.
 * 기존 구조처럼 getActiveSortedByTime()이 getActive()를 호출하면
 * getActive()에 @Cacheable을 붙여도 프록시를 거치지 않아 캐시가 동작하지 않는다.
 * 그래서 실제 조회를 private {@link #fetchActive()}로 내리고,
 * 외부에서 호출되는 세 메서드에 각각 캐시를 걸었다.
 *
 * <p><b>무효화</b><br>
 * 쓰기 작업에서는 {@code worship} 캐시를 통째로 비운다.
 * 순서나 카테고리가 바뀌면 세 결과가 함께 달라지므로, 키를 골라 지우는 것보다 안전하다.
 */
@Service
@RequiredArgsConstructor
public class WorshipScheduleService {

    private static final DateTimeFormatter SERVICE_TIME_FORMAT = DateTimeFormatter.ofPattern("H:mm");

    private final WorshipScheduleRepository worshipScheduleRepository;

    /** 실제 DB 조회 — 캐시 프록시를 우회하는 자기 호출을 피하려고 private으로 분리했다. */
    private List<WorshipSchedule> fetchActive() {
        return worshipScheduleRepository.findByIsActiveTrueOrderByDisplayOrderAsc();
    }

    /** 활성 예배 목록 (displayOrder 순). 캐시한 목록을 모든 요청이 같이 쓰므로 수정 불가로 반환한다. */
    @Cacheable(value = CacheConfig.WORSHIP, key = "'active'")
    @Transactional(readOnly = true)
    public List<WorshipSchedule> getActive() {
        return List.copyOf(fetchActive());
    }

    /** 메인 화면 등 시간순 노출이 필요한 곳에서 사용 — serviceTime("H:mm") 기준 오름차순 정렬. */
    @Cacheable(value = CacheConfig.WORSHIP, key = "'byTime'")
    @Transactional(readOnly = true)
    public List<WorshipSchedule> getActiveSortedByTime() {
        return fetchActive().stream()
                .sorted(Comparator.comparing(this::parseServiceTime))
                .toList();
    }

    /**
     * footer 등에서 대표로 노출할 주일예배 1건.
     * 활성 예배 중 SUNDAY 구분의 첫 항목(displayOrder 기준)을 사용한다.
     */
    @Cacheable(value = CacheConfig.WORSHIP, key = "'primarySunday'")
    @Transactional(readOnly = true)
    public Optional<WorshipSchedule> getPrimarySunday() {
        return fetchActive().stream()
                .filter(s -> "SUNDAY".equalsIgnoreCase(s.getCategory()))
                .findFirst();
    }

    private LocalTime parseServiceTime(WorshipSchedule schedule) {
        try {
            return LocalTime.parse(schedule.getServiceTime(), SERVICE_TIME_FORMAT);
        } catch (Exception e) {
            return LocalTime.MAX;
        }
    }

    @Transactional(readOnly = true)
    public List<WorshipSchedule> getAll() {
        return worshipScheduleRepository.findAllByOrderByDisplayOrderAsc();
    }

    @Transactional(readOnly = true)
    public WorshipSchedule getById(Long id) {
        return worshipScheduleRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("예배 정보를 찾을 수 없습니다."));
    }

    @CacheEvict(value = CacheConfig.WORSHIP, allEntries = true)
    @Transactional
    public WorshipSchedule create(WorshipSchedule schedule) {
        List<WorshipSchedule> category = byCategoryOrdered(schedule.getCategory());
        schedule.setDisplayOrder(category.isEmpty() ? 0 : category.size());
        return worshipScheduleRepository.save(schedule);
    }

    @CacheEvict(value = CacheConfig.WORSHIP, allEntries = true)
    @Transactional
    public WorshipSchedule update(Long id, WorshipSchedule updated) {
        WorshipSchedule schedule = getById(id);
        schedule.setName(updated.getName());
        schedule.setCategory(updated.getCategory());
        schedule.setServiceTime(updated.getServiceTime());
        schedule.setDescription(updated.getDescription());
        schedule.setIsActive(updated.getIsActive());
        return worshipScheduleRepository.save(schedule);
    }

    @CacheEvict(value = CacheConfig.WORSHIP, allEntries = true)
    @Transactional
    public void moveUp(Long id) {
        WorshipSchedule target = getById(id);
        List<WorshipSchedule> group = byCategoryOrdered(target.getCategory());
        normalize(group);
        int idx = indexOf(group, id);
        if (idx <= 0) return;
        group.get(idx).setDisplayOrder(idx - 1);
        group.get(idx - 1).setDisplayOrder(idx);
        worshipScheduleRepository.saveAll(group);
    }

    @CacheEvict(value = CacheConfig.WORSHIP, allEntries = true)
    @Transactional
    public void moveDown(Long id) {
        WorshipSchedule target = getById(id);
        List<WorshipSchedule> group = byCategoryOrdered(target.getCategory());
        normalize(group);
        int idx = indexOf(group, id);
        if (idx < 0 || idx >= group.size() - 1) return;
        group.get(idx).setDisplayOrder(idx + 1);
        group.get(idx + 1).setDisplayOrder(idx);
        worshipScheduleRepository.saveAll(group);
    }

    @CacheEvict(value = CacheConfig.WORSHIP, allEntries = true)
    @Transactional
    public void delete(Long id) {
        worshipScheduleRepository.deleteById(id);
    }

    private List<WorshipSchedule> byCategoryOrdered(String category) {
        return worshipScheduleRepository.findAllByOrderByDisplayOrderAsc().stream()
                .filter(s -> category.equals(s.getCategory()))
                .collect(Collectors.toList());
    }

    private void normalize(List<WorshipSchedule> list) {
        for (int i = 0; i < list.size(); i++) list.get(i).setDisplayOrder(i);
    }

    private int indexOf(List<WorshipSchedule> list, Long id) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId().equals(id)) return i;
        }
        return -1;
    }
}
