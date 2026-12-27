package com.church.website.controller;

import com.church.website.entity.NewFamily;
import com.church.website.repository.NewFamilyRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("공개 페이지 입력 방어")
class PublicPageInputTest {

    @Autowired private WebApplicationContext context;
    @Autowired private NewFamilyRepository newFamilyRepository;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @AfterEach
    void tearDown() {
        newFamilyRepository.deleteAll();
    }

    @Test
    void 새가족_등록에_id를_넣어도_남의_기록을_덮어쓰지_않는다() throws Exception {
        NewFamily original = newFamilyRepository.save(
                NewFamily.builder().name("김기존").phone("010-1111-2222").build());

        mockMvc.perform(post("/new-family/submit").with(csrf())
                        .param("id", original.getId().toString())
                        .param("name", "공격자").param("phone", "010-9999-9999")
                        .param("checked", "true").param("adminMemo", "조작"))
                .andExpect(redirectedUrl("/new-family/complete"));

        assertThat(newFamilyRepository.findById(original.getId()).orElseThrow().getName()).isEqualTo("김기존");
        NewFamily added = newFamilyRepository.findAll().stream()
                .filter(nf -> nf.getName().equals("공격자")).findFirst().orElseThrow();
        assertThat(added.getId()).isNotEqualTo(original.getId());
        assertThat(added.isChecked()).isFalse();
        assertThat(added.getAdminMemo()).isNull();
    }

    @Test
    void 음수_페이지는_첫_페이지를_보여준다() throws Exception {
        mockMvc.perform(get("/notice/list").param("page", "-1")).andExpect(status().isOk());
        mockMvc.perform(get("/sermon").param("page", "-1")).andExpect(status().isOk());
    }
}
