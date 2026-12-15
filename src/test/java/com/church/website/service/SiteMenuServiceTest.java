package com.church.website.service;

import com.church.website.config.CacheConfig;
import com.church.website.entity.SiteMenu;
import com.church.website.repository.SiteMenuRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("사이트 메뉴 서비스 테스트")
class SiteMenuServiceTest {

    @Autowired private SiteMenuService service;
    @Autowired private SiteMenuRepository repository;
    @Autowired private CacheManager cacheManager;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        cacheManager.getCache(CacheConfig.MENU).clear();
    }

    private SiteMenu menu(String name, String url, Long parentId, boolean active) {
        SiteMenu m = new SiteMenu();
        m.setName(name);
        m.setUrl(url);
        m.setParentId(parentId);
        m.setIsActive(active);
        return m;
    }

    @Test
    @DisplayName("대메뉴와 하위 메뉴를 등록한 순서대로 트리로 돌려준다")
    void buildsTreeInOrder() {
        SiteMenu about = service.create(menu("교회소개", "/about/church", null, true));
        service.create(menu("담임목사", "/about/pastor", about.getId(), true));
        service.create(menu("교역자", "/about/staff", about.getId(), true));
        service.create(menu("공지사항", "/notice/list", null, true));

        List<MenuItem> tree = service.getPublicMenus();

        assertThat(tree).extracting(MenuItem::name).containsExactly("교회소개", "공지사항");
        assertThat(tree.getFirst().children()).extracting(MenuItem::name).containsExactly("담임목사", "교역자");
        assertThat(service.getAllInTreeOrder()).extracting(SiteMenu::getName)
                .containsExactly("교회소개", "담임목사", "교역자", "공지사항");
    }

    @Test
    @DisplayName("숨긴 대메뉴는 하위 메뉴까지 공개 화면에 나오지 않는다")
    void hiddenParentHidesChildren() {
        SiteMenu about = service.create(menu("교회소개", "/about/church", null, false));
        service.create(menu("담임목사", "/about/pastor", about.getId(), true));
        SiteMenu worship = service.create(menu("예배", "/worship/schedule", null, true));
        service.create(menu("부서", "/worship/department", worship.getId(), false));

        List<MenuItem> tree = service.getPublicMenus();

        assertThat(tree).extracting(MenuItem::name).containsExactly("예배");
        assertThat(tree.getFirst().children()).isEmpty();
    }

    @Test
    @DisplayName("하위 메뉴가 있는 대메뉴는 지우지 못한다")
    void deleteParentWithChildrenRejected() {
        SiteMenu about = service.create(menu("교회소개", "/about/church", null, true));
        service.create(menu("담임목사", "/about/pastor", about.getId(), true));

        assertThatThrownBy(() -> service.delete(about.getId()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("하위 메뉴를 먼저 지우세요.");
    }

    @Test
    @DisplayName("내부 경로와 http(s) 링크만 받는다")
    void rejectsUnsafeUrl() {
        for (String bad : List.of("javascript:alert(1)", "//evil.com", "about/church", " ")) {
            assertThatThrownBy(() -> service.create(menu("x", bad, null, true)))
                    .as(bad).isInstanceOf(IllegalArgumentException.class);
        }
        service.create(menu("유튜브", "https://youtube.com/@church", null, true));
        service.create(menu("홈", "/", null, true));
    }

    @Test
    @DisplayName("메뉴는 2단까지만 만든다")
    void rejectsThirdLevel() {
        SiteMenu about = service.create(menu("교회소개", "/about/church", null, true));
        SiteMenu pastor = service.create(menu("담임목사", "/about/pastor", about.getId(), true));
        SiteMenu notice = service.create(menu("공지", "/notice/list", null, true));

        // 하위 메뉴 아래에 붙이기
        assertThatThrownBy(() -> service.create(menu("x", "/x", pastor.getId(), true)))
                .isInstanceOf(IllegalArgumentException.class);
        // 하위 메뉴를 가진 대메뉴를 다른 메뉴 아래로 옮기기
        assertThatThrownBy(() -> service.update(about.getId(), menu("교회소개", "/about/church", notice.getId(), true)))
                .isInstanceOf(IllegalArgumentException.class);
        // 자기 자신 아래로 옮기기
        assertThatThrownBy(() -> service.update(notice.getId(), menu("공지", "/notice/list", notice.getId(), true)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("순서는 같은 상위 메뉴 안에서만 바뀐다")
    void moveWithinSiblings() {
        SiteMenu a = service.create(menu("A", "/a", null, true));
        service.create(menu("A1", "/a1", a.getId(), true));
        SiteMenu a2 = service.create(menu("A2", "/a2", a.getId(), true));
        service.create(menu("B", "/b", null, true));

        service.moveUp(a2.getId());
        service.moveUp(a2.getId()); // 이미 맨 위라 그대로
        service.moveDown(a.getId());

        assertThat(service.getAllInTreeOrder()).extracting(SiteMenu::getName)
                .containsExactly("B", "A", "A2", "A1");
    }

    @Test
    @DisplayName("저장하면 공개 메뉴 캐시를 비워 바로 반영한다")
    void saveEvictsCache() {
        service.create(menu("공지", "/notice/list", null, true));
        assertThat(service.getPublicMenus()).hasSize(1);

        service.create(menu("설교", "/sermon", null, true));

        assertThat(service.getPublicMenus()).hasSize(2);
    }

    @Test
    @DisplayName("현재 주소에 맞는 메뉴를 강조한다")
    void activeFor() {
        MenuItem about = new MenuItem("교회소개", "/about/church", List.of(
                new MenuItem("교회소개", "/about/church", List.of()),
                new MenuItem("담임목사", "/about/pastor", List.of())));
        MenuItem notice = new MenuItem("공지", "/notice/list", List.of());
        MenuItem youtube = new MenuItem("유튜브", "https://youtube.com", List.of());

        assertThat(about.activeFor("/about/pastor")).isTrue();
        assertThat(about.activeFor("/about/unknown")).isFalse();
        assertThat(notice.activeFor("/notice/detail/3")).isTrue();
        assertThat(notice.activeFor("/sermon")).isFalse();
        assertThat(youtube.activeFor("/")).isFalse();
        assertThat(notice.activeFor(null)).isFalse();
    }
}
