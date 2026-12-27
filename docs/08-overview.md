# 08. 프로젝트 한눈에 보기

샘물교회 공식 웹사이트다. 방문자는 교회 소개, 예배 안내, 공지, 설교, 사역 사진, 오시는 길을 보고 새가족으로 등록한다.
교회 담당자는 관리자 화면(`/admin`)에서 이 내용을 코드 수정 없이 고친다. 화면은 Thymeleaf로 서버에서 그려 jar 하나로 배포한다.

이 문서는 그림 두 장으로 전체를 보여 준다. 기능 흐름은 [09-core-flows](09-core-flows.md)에, 운영 정보는 [10-operations](10-operations.md)에 있다.

## 그림 1. 시스템 구성

```mermaid
flowchart LR
    V[방문자 브라우저]
    AD[교회 담당자 브라우저]

    subgraph EC2["AWS EC2 t4g.small (서울, Ubuntu)"]
        NG[Nginx<br/>443·80, Let's Encrypt]
        APP[Spring Boot 앱<br/>systemd church-website<br/>8080]
        DB[(MySQL<br/>church_db)]
        UP[/업로드 폴더<br/>/var/church/uploads/]
    end

    KM[카카오맵 API]
    YT[YouTube]
    DEV[개발 PC<br/>bootJar + deploy-wsl.sh]

    V -- HTTPS --> NG
    AD -- HTTPS --> NG
    NG -- "/uploads/" --> UP
    NG -- 나머지 --> APP
    APP --> DB
    APP -- 사진·설교 파일 저장 --> UP
    V -. 지도 스크립트 .-> KM
    V -. 설교 영상 iframe .-> YT
    DEV -- "scp + 서비스 재시작" --> APP
```

| 칸 | 하는 일 |
|---|---|
| Nginx | HTTPS를 풀어 앱에 넘기고, 업로드 파일은 앱을 거치지 않고 바로 내준다 |
| 앱 | 공개 화면과 관리자 화면을 그린다. footer 정보와 메뉴는 메모리 캐시(Caffeine)에 둔다 |
| MySQL | 같은 서버에 직접 설치했다(RDS 아님). 공지·설교·주보·교회 정보·관리자 계정을 담는다 |
| 업로드 폴더 | 사역 사진, 사람 사진, 설교 영상·음성. DB에는 웹 주소만 저장한다 |
| 개발 PC | jar를 빌드해 스크립트로 서버에 올린다. CI는 없다 |

## 그림 2. 기능 지도

```mermaid
flowchart TB
    subgraph 공개["방문자 화면 (로그인 없음)"]
        direction TB
        M[메인<br/>슬라이드·예배 시간·최신 공지·설교]
        AB[교회 소개<br/>담임목사·섬기는 사람들·부서]
        WS[예배 안내<br/>예배 시간표]
        NT[공지<br/>팝업 포함]
        SR[설교<br/>YouTube 또는 파일]
        MP[사역 사진]
        LC[오시는 길<br/>카카오맵]
        NF[새가족 등록 폼]
    end

    subgraph 관리["관리자 화면 /admin (ROLE_ADMIN)"]
        direction TB
        CMS[콘텐츠<br/>공지·설교·주보·사역 사진]
        INFO[교회 정보<br/>교회·담임목사·섬기는 사람들·예배 시간표·부서·위치]
        MENU[사이트 메뉴<br/>대메뉴·하위 메뉴]
        NFA[새가족 확인]
        ACC[관리자 계정·설정]
    end

    CMS --> NT
    CMS --> SR
    CMS --> MP
    INFO --> AB
    INFO --> WS
    INFO --> LC
    MENU -. 모든 공개 화면 상단 .-> M
    NF --> NFA
```

| 묶음 | 핵심 | 자세한 문서 |
|---|---|---|
| 공개 | 모든 주소가 공개다. 로그인이 필요한 기능은 반드시 `/admin/` 아래에 둔다 | [01](01-architecture.md), [02](02-security.md) |
| 관리 | 관리자 기능은 `AdminController` 한 클래스에 모여 있다. POST 오류는 flash 메시지로 돌려준다 | [01](01-architecture.md), [03](03-exception-handling.md) |
| 데이터 | 엔티티 14개. 검색이 바뀌는 공지·새가족·설교만 QueryDSL을 쓴다 | [04](04-data-and-querydsl.md) |
| 파일 | 사진·설교 파일은 디스크에, DB엔 주소만. 이름은 UUID로 새로 짓는다 | [05](05-file-upload.md) |

## 기술 스택

| 영역 | 쓰는 것 |
|---|---|
| 서버 | Java 21, Spring Boot 4.2.1, Spring Security(폼 로그인·세션), Spring Data JPA, QueryDSL 5.1 |
| 화면 | Thymeleaf, thymeleaf-extras-springsecurity6 |
| 저장소 | MySQL(운영·로컬), H2(테스트 전용), Caffeine 캐시 |
| 외부 | 카카오맵 JS API, YouTube iframe, Google Fonts |
| 배포 | AWS EC2, Nginx, Let's Encrypt(certbot), systemd, 셸 스크립트 |

## 더 읽을 곳

| 알고 싶은 것 | 문서 |
|---|---|
| 패키지와 계층 | [01-architecture](01-architecture.md) |
| 로그인·보안 헤더 | [02-security](02-security.md) |
| 배포와 서버 설정 | [07-deploy-and-ops](07-deploy-and-ops.md) |
| 면접용 설명 | [INTERVIEW](INTERVIEW.md) |
