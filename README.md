# 샘물교회 공식 웹사이트 ⛪

교회의 소식과 예배 정보를 온라인으로 전달하고, 관리자가 콘텐츠를 직접 운영할 수 있도록 만든 **교회 공식 웹사이트**입니다.
방문자를 위한 공개 페이지와 교역자·관리자를 위한 관리자 페이지로 구성되어 있으며, 실제 운영·배포를 전제로 개발되었습니다.

## 📌 프로젝트 개요

- **주제**: 교회 홈페이지 (공개 사이트 + 콘텐츠 관리 시스템)
- **목표**: 교회 소개, 예배 안내, 공지사항, 설교 영상, 주보 등 모든 콘텐츠를 관리자 페이지에서 직접 등록·수정할 수 있는 실사용 웹사이트 구축
- **특징**: 별도의 프론트엔드 프레임워크 없이 Thymeleaf 서버 사이드 렌더링(SSR)으로 구현하여 배포 구조가 단순하고 SEO에 유리

## 🛠 기술 스택

| 구분 | 기술 |
|------|------|
| Language | Java 21 |
| Framework | Spring Boot 4.2.1 (Spring MVC) |
| Template Engine | Thymeleaf + thymeleaf-extras-springsecurity6 |
| Security | Spring Security, BCryptPasswordEncoder |
| ORM / Query | Spring Data JPA, QueryDSL 5.1 (동적 쿼리) |
| Database | MySQL (운영), H2 (테스트) |
| Build Tool | Gradle |
| Library | Lombok, Bean Validation |
| External API | 카카오맵 API (오시는길) |

## ✨ 주요 기능

### 공개 페이지 (방문자용)

- **메인 페이지**: 메인 이미지 슬라이드, 예배 시간표 (관리자 설정과 실시간 연동)
- **교회 소개**: 교회 안내, 담임목사 소개, 섬기는 사람들
- **예배 안내**: 예배 시간표, 부서(교회학교) 소개
- **공지사항**: 목록 / 상세 조회, 검색
- **설교 영상**: YouTube 연동 설교 영상 목록 / 상세
- **새가족 등록**: 방문자가 직접 등록하는 새가족 신청 폼
- **오시는 길**: 카카오맵 API 기반 위치 안내

### 관리자 페이지 (`/admin`)

- **콘텐츠 관리**: 공지사항, 설교 영상, 주보(예배 식순·찬양·설교 노트, 인쇄용 뷰 지원), 사역 사진 CRUD
- **교회 정보 관리**: 교회 소개, 담임목사, 섬기는 사람들, 예배 시간표, 부서 관리
- **새가족 관리**: 등록된 새가족 목록 / 상세 조회
- **계정 관리**: 관리자 계정 생성·비밀번호 변경
- **사이트 설정**: 메인 이미지, 교회 위치 정보 관리

## 🏗 아키텍처

```
Controller → Service → Repository (JPA / QueryDSL) → MySQL
```

- **Controller**: URL 라우팅만 담당, 비즈니스 로직은 Service에 위임
- **Service**: 비즈니스 로직 처리
- **Repository**: 단순 조회는 Spring Data JPA 메서드명 쿼리, 검색·필터링은 QueryDSL

### QueryDSL 커스텀 Repository 패턴

동적 쿼리가 필요한 엔티티(`Notice`, `NewFamily`, `Sermon`)는 3파일 구조로 분리했습니다.

```
NoticeRepositoryCustom   → 인터페이스 (메서드 선언)
NoticeRepositoryImpl     → 구현체 (JPAQueryFactory 사용)
NoticeRepository         → JpaRepository + Custom 상속
```

### 보안 설계

- `/admin/**` 경로는 `ROLE_ADMIN` 권한 필요, 나머지는 공개
- DB `User` 엔티티 기반 인증 (`CustomUserDetailsService`)
- 비밀번호 BCrypt 단방향 암호화
- **로그인 시도 제한**: 5회 연속 실패 시 15분 잠금 (`LoginAttemptService`)

### 예외 처리

역할을 두 레이어로 분리해 일관된 사용자 경험을 제공합니다.

- **POST 요청** (`BaseController`): 비즈니스 규칙 위반은 flash 메시지로 그대로 노출, 시스템 오류는 일반 메시지만 노출하고 상세는 로그에 기록
- **GET 요청** (`GlobalExceptionHandler`): `EntityNotFoundException` → 404 페이지, 그 외 → 500 페이지

## 📁 프로젝트 구조

```
src/main/java/com/church/website
├── config/         # Security, QueryDSL, 예외 처리, 인터셉터
├── controller/     # Main(공개) / Admin(관리자) / Login / NewFamily
├── service/        # 비즈니스 로직
├── repository/     # JPA + QueryDSL (Custom / Impl 분리)
├── entity/         # JPA 엔티티
└── exception/      # 커스텀 예외

src/main/resources
├── templates/      # Thymeleaf 템플릿 (공개 페이지 + admin)
└── static/         # CSS, JS, 업로드 이미지
```

### 주요 엔티티

| 엔티티 | 설명 |
|--------|------|
| `User` | 관리자 계정 |
| `Notice` | 공지사항 |
| `Sermon` | 설교 영상 (YouTube URL 기반) |
| `Bulletin` | 주보 (예배 식순, 찬양, 설교 노트) |
| `NewFamily` | 새가족 등록 정보 |
| `ChurchInfo` / `Pastor` / `StaffMember` | 교회 소개 정보 |
| `WorshipSchedule` / `Department` | 예배 시간표 / 부서 |
| `MinistryPhoto` / `MainImage` / `Location` | 사역 사진 / 메인 이미지 / 교회 위치 |

## 🚀 실행 방법

### 사전 준비

- Java 21
- MySQL (데이터베이스 `church_db` 생성)
- 환경변수 설정
  ```
  DB_USERNAME=<MySQL 사용자명>
  DB_PASSWORD=<MySQL 비밀번호>
  ```
- 카카오맵 API 키 설정 (`kakao.map.api.key`)

### 빌드 및 실행

```bash
# 빌드
./gradlew build

# 실행
./gradlew bootRun

# 테스트
./gradlew test
```

서버 실행 후 `http://localhost:8080` 접속

| URL | 설명 |
|-----|------|
| `/` | 메인 페이지 |
| `/login` | 관리자 로그인 |
| `/admin` | 관리자 대시보드 (로그인 필요) |
