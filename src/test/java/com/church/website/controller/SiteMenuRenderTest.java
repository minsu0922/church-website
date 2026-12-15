package com.church.website.controller;

import com.church.website.config.CacheConfig;
import com.church.website.entity.SiteMenu;
import com.church.website.repository.SiteMenuRepository;
import com.church.website.service.SiteMenuService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("공개 화면 메뉴 표시 테스트")
class SiteMenuRenderTest {

    @Autowired private WebApplicationContext context;
    @Autowired private SiteMenuService service;
    @Autowired private SiteMenuRepository repository;
    @Autowired private CacheManager cacheManager;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        repository.deleteAll();
        cacheManager.getCache(CacheConfig.MENU).clear();

        SiteMenu about = service.create(SiteMenu.builder().name("우리교회").url("/about/church").isActive(true).build());
        service.create(SiteMenu.builder().name("목사님인사").url("/about/pastor").parentId(about.getId()).isActive(true).build());
        service.create(SiteMenu.builder().name("숨김메뉴").url("/hidden").isActive(false).build());
    }

    @Test
    @DisplayName("메인 화면과 공통 화면 모두 DB 메뉴를 PC·모바일에 그린다")
    void rendersDbMenus() throws Exception {
        for (String url : new String[]{"/", "/about/church"}) {
            String html = mvc.perform(get(url)).andReturn().getResponse().getContentAsString();
            // PC 1번 + 모바일 1번
            assertThat(count(html, "우리교회")).as(url).isEqualTo(2);
            assertThat(count(html, "목사님인사")).as(url).isEqualTo(2);
            assertThat(html).as(url).doesNotContain("숨김메뉴").doesNotContain("부서별 안내");
        }
    }

    @Test
    @DisplayName("지금 보는 화면의 메뉴를 강조한다")
    void highlightsCurrentMenu() throws Exception {
        String html = mvc.perform(get("/about/pastor")).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("<a href=\"/about/pastor\" class=\"active\">목사님인사</a>");
        assertThat(html).contains("<a href=\"/about/church\" class=\"active\">우리교회</a>");
    }

    private int count(String s, String sub) {
        return s.split(sub, -1).length - 1;
    }
}
