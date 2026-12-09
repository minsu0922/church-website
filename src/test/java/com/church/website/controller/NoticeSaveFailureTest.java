package com.church.website.controller;

import com.church.website.service.NoticeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("공지 저장 실패")
class NoticeSaveFailureTest {

    @Autowired private WebApplicationContext context;
    @MockitoBean private NoticeService noticeService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void 저장에_실패하면_쓰던_글이_남은_폼에_안내를_띄운다() throws Exception {
        given(noticeService.createNotice(any())).willThrow(new IllegalStateException("db down"));

        mockMvc.perform(post("/admin/notices/save").with(user("admin").roles("ADMIN")).with(csrf())
                        .param("title", "성탄 예배 안내")
                        .param("content", "지우면 안 되는 긴 본문"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/notice/form"))
                .andExpect(model().attributeExists("error"))
                .andExpect(content().string(containsString("지우면 안 되는 긴 본문")))
                .andExpect(content().string(containsString("alert-error")));
    }
}
