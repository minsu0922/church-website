# 09. 핵심 흐름

사이트를 움직이는 흐름 넷을 그림과 규칙으로 정리했다. 방문자가 화면을 보는 흐름, 새가족 등록, 관리자가 내용을 고치는 흐름, 배포다.
전체 구성은 [08-overview](08-overview.md)에, 운영 정보는 [10-operations](10-operations.md)에 있다.

## 1. 방문자가 화면을 본다

```mermaid
sequenceDiagram
    participant B as 방문자 브라우저
    participant N as Nginx
    participant S as Spring Security
    participant C as MainController
    participant A as PublicFooterAdvice
    participant K as Caffeine 캐시
    participant D as MySQL

    B->>N: GET /notice/3
    N->>S: 프록시 (X-Forwarded-*)
    S->>C: 공개 주소라 통과
    C->>A: footer·메뉴 값 요청
    A->>K: location·worship·메뉴
    alt 캐시에 있음
        K-->>A: 저장해 둔 값
    else 없거나 10분 지남
        K->>D: 조회 후 저장
    end
    C->>D: 공지 조회 + 조회수 +1 (UPDATE 한 번)
    C-->>B: Thymeleaf로 그린 HTML
    B->>N: /uploads/... 사진
    N-->>B: 디스크에서 바로
```

| 규칙 | 내용 |
|---|---|
| 접근 | `/admin/**`만 로그인이 필요하다. 없는 주소는 로그인 화면이 아니라 404다 |
| footer·메뉴 | `MainController` 화면에만 넣는다. 관리자 화면에서는 조회하지 않는다 |
| 캐시 | 10분 만료. 관리자가 저장하면 커밋 뒤에 비운다. 롤백하면 비우지 않는다 |
| 팝업 공지 | `popup = true`이고 지금이 시작·종료 일시 사이일 때만 메인에 뜬다 |
| 오류 | GET 화면 예외는 `GlobalExceptionHandler`가 `error/404`·`error/500`으로 그린다 |

자세한 문서: [02-security](02-security.md), [06-cache](06-cache.md)

## 2. 새가족이 등록하고 담당자가 확인한다

```mermaid
flowchart LR
    F[방문자<br/>/new-family 폼] -->|POST /new-family/submit| V{입력 검증}
    V -->|실패| F2[같은 화면에 오류 표시]
    V -->|통과| R[NewFamilyService.register<br/>이름·전화·방문 경로·메모만 옮겨 새로 저장]
    R --> OK[/new-family/complete/]
    R --> L[(new_family<br/>checked = false)]
    L --> AD[관리자 새가족 목록<br/>이름·확인 여부로 검색]
    AD -->|확인 처리| C1[checked = true]
    AD -->|메모 저장| C2[adminMemo]
```

| 규칙 | 내용 |
|---|---|
| 덮어쓰기 방지 | 폼 값을 그대로 저장하지 않는다. 방문자 칸만 옮겨 새 행을 만들어, id를 넣어 남의 기록을 고치지 못한다 |
| 오류 표시 | redirect 없이 같은 화면에 보여 준다(`BaseController.runWithModel`) |
| 개인정보 | 이름과 전화번호가 DB에 남는다. 지우는 기한은 정하지 않았다 |

자세한 문서: [03-exception-handling](03-exception-handling.md), [04-data-and-querydsl](04-data-and-querydsl.md)

## 3. 담당자가 로그인해 내용을 고친다

```mermaid
sequenceDiagram
    participant B as 담당자 브라우저
    participant S as Spring Security
    participant L as LoginAttemptService
    participant AC as AdminController
    participant SV as 서비스
    participant FS as 업로드 폴더
    participant D as MySQL

    B->>S: POST /login (CSRF 토큰 포함)
    alt 실패
        S->>L: 아이디별 실패 +1
        L-->>B: 5번째부터 /login?blocked=true
    else 성공
        S-->>B: 세션 30분, /admin 으로
    end
    B->>AC: POST /admin/sermon/... (파일 포함)
    AC->>SV: BaseController.run()으로 감싸 호출
    SV->>FS: 확장자·MIME 검사 뒤 UUID 이름으로 저장
    SV->>D: 웹 주소 저장 (트랜잭션)
    D-->>SV: 커밋
    SV->>FS: 커밋 뒤 옛 파일 삭제
    SV->>SV: 커밋 뒤 관련 캐시 비우기
    AC-->>B: flash 메시지 + redirect
```

| 규칙 | 내용 |
|---|---|
| 세션 | 30분, 같은 계정 동시 로그인 1개. 밀려나면 `/login?expired=true` |
| 잠금 | 5번 틀리면 잠금 화면을 띄우지만 맞는 비밀번호는 여전히 통과한다. 고칠 거리다([02](02-security.md) 「알아 둘 한계」) |
| POST 오류 | 업무 규칙 위반(`IllegalArgumentException`)은 메시지를 그대로, 그 밖의 예외는 일반 문구만 보여 준다 |
| 파일 | 사진은 jpg·png·gif·webp, 설교는 mp4·webm·mp3·m4a. 한 파일 100MB까지 |
| 자기 계정 | 지금 로그인한 계정은 끄거나 지우지 못한다 |

자세한 문서: [02-security](02-security.md), [03-exception-handling](03-exception-handling.md), [05-file-upload](05-file-upload.md)

## 4. 배포한다

```mermaid
flowchart LR
    A[개발 PC<br/>gradlew clean bootJar] --> B[C:/deploy/app.jar]
    B --> C[WSL에서<br/>deploy/deploy-wsl.sh]
    C -->|scp| D[서버 홈 ~/app.jar]
    D --> E[app.jar → app-prev.jar<br/>새 jar로 교체]
    E --> F[systemctl restart church-website]
    F --> G{60초 안에<br/>메인 200?}
    G -->|예| H[성공]
    G -->|아니오| I[로그 보는 명령 안내<br/>롤백은 손으로]
```

| 규칙 | 내용 |
|---|---|
| CI | 없다. 빌드·테스트는 개발 PC에서 돌린다 |
| 다운타임 | 재시작하는 30~60초 동안 사이트가 끊긴다 |
| 롤백 | `app-prev.jar`를 `app.jar`로 되돌리고 재시작한다. 한 단계 전까지만 남는다 |
| 확인 범위 | 메인 화면이 200인지만 본다. DB가 끊겨도 성공으로 볼 수 있다 |

자세한 문서: [07-deploy-and-ops](07-deploy-and-ops.md)
