# 01. 구조

방문자용 공개 화면과 관리자 화면(`/admin/**`)을 한 애플리케이션에서 서버 렌더링으로 그린다.
프런트엔드 프레임워크 없이 Thymeleaf로 HTML을 만들어, 배포할 것이 jar 하나다.

## 계층

```
요청 → Spring Security 필터 → Controller → Service → Repository(JPA, QueryDSL) → MySQL
```

| 계층 | 맡는 일 |
|---|---|
| Controller | 주소를 받아 서비스를 부르고 화면 이름을 돌려준다. 예외 처리는 `BaseController`의 헬퍼로 모은다 |
| Service | 비즈니스 규칙, `@Transactional`, 파일 저장·삭제, 캐시 |
| Repository | 단순 조회는 메서드 이름 쿼리, 검색은 QueryDSL |

## 패키지

```
com.church.website
├── config/       보안, QueryDSL, 캐시, 예외 처리, 로그 인터셉터, footer 데이터
├── controller/   MainController(공개), AdminController(관리자), Login, NewFamily, Favicon
├── service/      엔티티마다 하나
├── repository/   JPA + QueryDSL(Custom / Impl)
├── entity/       JPA 엔티티 13개
└── exception/    EntityNotFoundException
```

관리자 기능 60여 개 주소는 `AdminController` 한 클래스(약 40KB)에 모여 있다.
기능이 늘면 공지·설교·주보처럼 화면 묶음별로 나누는 편이 읽기 쉽다.

## 화면 공통 조각

| 조각 | 쓰는 곳 |
|---|---|
| `fragments/head.html` | 공개 화면의 `<head>` |
| `fragments/public.html` | 공개 화면의 머리글·바닥글(nav, footer) |
| `admin/fragments/layout.html` | 관리자 화면의 틀과 사이드바 |

footer에는 교회 주소·전화·주일예배 시간이 들어간다. 컨트롤러 메서드마다 이 값을 담지 않도록
`PublicFooterAdvice`(`@ControllerAdvice(assignableTypes = MainController.class)`)가 한곳에서 모델에 넣는다.
범위를 `MainController`로 좁혀 관리자 화면에서는 이 조회가 일어나지 않는다.

## 주요 기능

| 구분 | 기능 |
|---|---|
| 공개 | 메인(슬라이드, 예배 시간, 최신 공지·설교), 교회 소개, 예배 안내, 공지, 사역 사진, 설교, 오시는 길(카카오맵), 새가족 등록 |
| 관리자 | 공지(팝업 기간 포함), 사역 사진, 새가족, 설교(YouTube 또는 파일), 주보(인쇄용 화면), 교회 정보, 담임목사, 섬기는 사람들, 예배 시간표, 부서, 계정, 설정 |

## 알아 둘 한계

- 메인 슬라이드(`MainImage`)는 관리자 화면이 없다. `MainController`만 읽고, 바꾸려면 DB를 직접 고친다. README의 "사이트 설정: 메인 이미지"와 다르다.
- `PROJECT_SPEC.md`(2026-04-28)는 주보, 교회 정보, 예배·부서 관리가 생기기 전 내용이다. 엔티티 목록은 `CLAUDE.md`가 최신이다.