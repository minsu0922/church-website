package com.church.website.service;

import com.church.website.config.CacheConfig;
import com.church.website.entity.SiteMenu;
import com.church.website.exception.EntityNotFoundException;
import com.church.website.repository.SiteMenuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 공개 사이트 상단 메뉴 관리. 메뉴는 대메뉴와 하위 메뉴 2단까지 둔다.
 * 규칙 위반은 IllegalArgumentException으로 던져 관리자 화면에 메시지를 그대로 보인다.
 */
@Service
@RequiredArgsConstructor
public class SiteMenuService {

    private final SiteMenuRepository repository;

    /** 모든 공개 화면이 읽으므로 캐시한다. 숨긴 대메뉴는 하위 메뉴까지 뺀다. */
    @Cacheable(value = CacheConfig.MENU, key = "'public'")
    @Transactional(readOnly = true)
    public List<MenuItem> getPublicMenus() {
        List<SiteMenu> all = repository.findAllByOrderByDisplayOrderAscIdAsc();
        return all.stream()
                .filter(m -> m.getParentId() == null && m.getIsActive())
                .map(top -> new MenuItem(top.getName(), top.getUrl(), all.stream()
                        .filter(c -> top.getId().equals(c.getParentId()) && c.getIsActive())
                        .map(c -> new MenuItem(c.getName(), c.getUrl(), List.of()))
                        .toList()))
                .toList();
    }

    /** 관리자 목록용: 대메뉴 바로 뒤에 그 하위 메뉴가 오는 순서. */
    @Transactional(readOnly = true)
    public List<SiteMenu> getAllInTreeOrder() {
        List<SiteMenu> all = repository.findAllByOrderByDisplayOrderAscIdAsc();
        List<SiteMenu> result = new ArrayList<>();
        for (SiteMenu top : all) {
            if (top.getParentId() != null) continue;
            result.add(top);
            all.stream().filter(c -> top.getId().equals(c.getParentId())).forEach(result::add);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<SiteMenu> getTopLevel() {
        return repository.findAllByOrderByDisplayOrderAscIdAsc().stream()
                .filter(m -> m.getParentId() == null).toList();
    }

    @Transactional(readOnly = true)
    public SiteMenu getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("메뉴를 찾을 수 없습니다."));
    }

    @CacheEvict(value = CacheConfig.MENU, allEntries = true)
    @Transactional
    public SiteMenu create(SiteMenu input) {
        validate(null, input);
        SiteMenu menu = new SiteMenu();
        copy(input, menu);
        menu.setDisplayOrder(siblings(input.getParentId()).size());
        return repository.save(menu);
    }

    @CacheEvict(value = CacheConfig.MENU, allEntries = true)
    @Transactional
    public SiteMenu update(Long id, SiteMenu input) {
        SiteMenu menu = getById(id);
        validate(menu, input);
        if (!Objects.equals(menu.getParentId(), input.getParentId())) {
            menu.setDisplayOrder(siblings(input.getParentId()).size()); // 새 상위 메뉴의 맨 끝으로
        }
        copy(input, menu);
        return repository.save(menu);
    }

    @CacheEvict(value = CacheConfig.MENU, allEntries = true)
    @Transactional
    public void delete(Long id) {
        if (hasChildren(id)) throw new IllegalArgumentException("하위 메뉴를 먼저 지우세요.");
        repository.deleteById(id);
    }

    @CacheEvict(value = CacheConfig.MENU, allEntries = true)
    @Transactional
    public void moveUp(Long id) {
        move(id, -1);
    }

    @CacheEvict(value = CacheConfig.MENU, allEntries = true)
    @Transactional
    public void moveDown(Long id) {
        move(id, 1);
    }

    private void move(Long id, int delta) {
        List<SiteMenu> list = siblings(getById(id).getParentId());
        for (int i = 0; i < list.size(); i++) list.get(i).setDisplayOrder(i);
        int idx = -1;
        for (int i = 0; i < list.size(); i++) if (list.get(i).getId().equals(id)) idx = i;
        int target = idx + delta;
        if (target < 0 || target >= list.size()) return;
        list.get(idx).setDisplayOrder(target);
        list.get(target).setDisplayOrder(idx);
        repository.saveAll(list);
    }

    private void validate(SiteMenu existing, SiteMenu input) {
        if (input.getName() == null || input.getName().isBlank())
            throw new IllegalArgumentException("메뉴 이름을 입력하세요.");
        String url = input.getUrl() == null ? "" : input.getUrl().trim();
        boolean internal = url.startsWith("/") && !url.startsWith("//");
        boolean external = url.startsWith("http://") || url.startsWith("https://");
        if (!internal && !external)
            throw new IllegalArgumentException("주소는 /로 시작하거나 http:// 또는 https://로 시작해야 합니다.");
        input.setUrl(url);

        Long parentId = input.getParentId();
        if (parentId == null) return;
        if (existing != null && parentId.equals(existing.getId()))
            throw new IllegalArgumentException("자기 자신을 상위 메뉴로 고를 수 없습니다.");
        if (getById(parentId).getParentId() != null)
            throw new IllegalArgumentException("메뉴는 2단까지만 만들 수 있습니다.");
        if (existing != null && hasChildren(existing.getId()))
            throw new IllegalArgumentException("하위 메뉴가 있는 대메뉴는 다른 메뉴 아래로 옮길 수 없습니다.");
    }

    private void copy(SiteMenu from, SiteMenu to) {
        to.setName(from.getName().trim());
        to.setUrl(from.getUrl());
        to.setParentId(from.getParentId());
        to.setIsActive(from.getIsActive() == null || from.getIsActive());
    }

    private List<SiteMenu> siblings(Long parentId) {
        return repository.findAllByOrderByDisplayOrderAscIdAsc().stream()
                .filter(m -> Objects.equals(m.getParentId(), parentId)).toList();
    }

    private boolean hasChildren(Long id) {
        return repository.findAllByOrderByDisplayOrderAscIdAsc().stream()
                .anyMatch(m -> id.equals(m.getParentId()));
    }
}
