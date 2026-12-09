package com.church.website.security;

import com.church.website.entity.User;
import com.church.website.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

// 실패 횟수는 앱 전체가 공유하므로 테스트마다 다른 아이디를 쓴다.
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("로그인 잠금 테스트")
class LoginLockTest {

    private static final String PASSWORD = "correct-password-1";

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private void createAdmin(String username) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(PASSWORD));
        user.setRole("ROLE_ADMIN");
        userRepository.save(user);
    }

    @Test
    @DisplayName("비밀번호가 맞으면 관리자 화면으로 간다")
    void loginSuccess() throws Exception {
        createAdmin("lock-ok");
        mockMvc.perform(formLogin("/login").user("lock-ok").password(PASSWORD))
                .andExpect(authenticated())
                .andExpect(redirectedUrl("/admin"));
    }

    @Test
    @DisplayName("다섯 번 틀려 잠기면 맞는 비밀번호도 막는다")
    void lockedEvenWithCorrectPassword() throws Exception {
        createAdmin("lock-guess");
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(formLogin("/login").user("lock-guess").password("wrong"));
        }
        mockMvc.perform(formLogin("/login").user("lock-guess").password(PASSWORD))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?blocked=true"));
    }

    @Test
    @DisplayName("대소문자를 바꿔 넣어도 같은 아이디로 센다")
    void caseInsensitiveCount() throws Exception {
        createAdmin("lock-case");
        String[] variants = {"lock-case", "LOCK-CASE", "Lock-Case", "lock-CASE", "LOCK-case"};
        for (String v : variants) {
            mockMvc.perform(formLogin("/login").user(v).password("wrong"));
        }
        mockMvc.perform(formLogin("/login").user("lock-case").password(PASSWORD))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?blocked=true"));
    }
}
