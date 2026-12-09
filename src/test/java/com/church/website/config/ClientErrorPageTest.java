package com.church.website.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("잘못 보낸 요청 화면")
class ClientErrorPageTest {

    @Autowired private WebApplicationContext context;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void 받지_않는_요청_방식은_500이_아니라_405다() throws Exception {
        mockMvc.perform(post("/notice/detail/1").with(csrf()))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(view().name("error/4xx"))
                .andExpect(content().string(containsString("지원하지 않는 요청 방식입니다.")));
    }

    @Test
    void 숫자_자리에_글자를_넣으면_400이다() throws Exception {
        mockMvc.perform(get("/notice/detail/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/4xx"));
    }

    @Test
    void 큰_파일은_413이다() {
        assertThat(GlobalExceptionHandler.clientErrorStatus(new MaxUploadSizeExceededException(1))).isEqualTo(413);
    }

    @Test
    void 서버_오류는_4xx로_보지_않는다() {
        assertThat(GlobalExceptionHandler.clientErrorStatus(new IllegalStateException())).isZero();
    }
}
