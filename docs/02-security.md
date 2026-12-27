# 02. 보안

관리자만 로그인하고, 나머지는 모두 공개다. 로그인은 세션 기반 폼 로그인이다.

## 접근 규칙

| 주소 | 규칙 |
|---|---|
| `/admin/**` | `ROLE_ADMIN` |
| 그 밖의 모든 주소 | 공개(`permitAll`) |

나머지를 `authenticated()`로 두면 없는 주소가 404 대신 로그인 화면으로 간다(2026-10-18에 바꿈).
그래서 로그인이 필요한 새 기능은 반드시 `/admin/` 아래에 둔다.

## 로그인과 세션

| 항목 | 설정 |
|---|---|
| 로그인 | `/login` 폼. 성공하면 `/admin`, 실패하면 `/login?error=true` |
| 계정 | DB `User` 엔티티. `CustomUserDetailsService`가 읽는다. `enabled=false`면 스프링이 로그인을 거절한다 |
| 비밀번호 | BCrypt 해시. 8자 이상, 대문자·소문자·숫자 각 1개 이상(`UserService`) |
| 세션 | 30분. 같은 계정 동시 로그인 1개. 밀려나면 `/login?expired=true` |
| 로그아웃 | 세션 무효화, `JSESSIONID` 쿠키 삭제 |
| CSRF | 켜져 있다. Thymeleaf `th:action`이 토큰을 넣는다 |

관리자 화면에서 지금 로그인한 계정을 끄거나 지우는 것은 `AdminController`가 막는다.

## 보안 헤더

| 헤더 | 값과 이유 |
|---|---|
| `X-Frame-Options` | `DENY`. 다른 사이트가 iframe으로 감싸 클릭을 가로채지 못한다 |
| `X-Content-Type-Options` | `nosniff` |
| `Referrer-Policy` | `strict-origin-when-cross-origin` |
| `Content-Security-Policy` | 스크립트는 자기 사이트와 카카오 CDN만, 글꼴은 Google Fonts만, iframe은 YouTube만 허용 |

카카오 SDK가 스크립트를 받는 주소를 바꿀 때마다 지도가 꺼졌다. 2026-05에 `t1.daumcdn.net`, 2026-10-22에 `t1.kakaocdn.net`을 더했다.
`KakaoMapCspTest`가 이 주소가 CSP에 있는지 확인한다.

## 로그인 시도 제한

`LoginAttemptService`가 아이디별 실패 횟수를 메모리(`ConcurrentHashMap`)에 센다.
5번 틀리면 `/login?blocked=true`로 보내고, 첫 실패부터 15분이 지나면 기록을 지운다. 성공하면 바로 지운다.

## 알아 둘 한계

- **잠금이 로그인을 막지 않는다.** `isBlocked()`를 부르는 곳이 실패 처리기 한 곳뿐이다. 5번 틀린 뒤에도 맞는 비밀번호를 넣으면 로그인되고, 비밀번호 대입도 계속할 수 있다. 막으려면 인증 전에(`UserDetailsService`나 필터) 잠금을 확인한다. 코드를 읽고 판단했고, 실행해서 확인하지는 않았다.
- 실패 횟수는 아이디로만 센다. 누구나 관리자 아이디로 5번 틀려 15분 동안 잠금 화면을 띄울 수 있다. 서버를 재시작하면 기록이 사라진다.
- 명세는 "로그인 실패 시 username 미기록"이라고 하지만, `SecurityConfig`와 `CustomUserDetailsService`가 실패한 아이디를 WARN 로그에 남긴다.
- CSP의 `img-src`가 `*`라 어느 사이트의 이미지든 불러온다. `script-src`에 `'unsafe-inline'`이 있어 주입된 인라인 스크립트는 막지 못한다.
- `RequestLoggingInterceptor`는 `X-Forwarded-For`의 첫 값을 IP로 적는다. 누구나 바꿔 보낼 수 있는 값이라 로그의 IP를 믿으면 안 된다.