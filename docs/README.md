# 샘물교회 웹사이트 설계 문서

교회 홈페이지와 관리자 화면(CMS)을 Spring Boot 4.2.1과 Thymeleaf로 만든 프로젝트의 설계와 개발 이력이다.
2026-12-02에 코드, `PROJECT_SPEC.md`, 커밋 62개를 읽고 정리했다.

## 처음 보는 사람은

[08-overview](08-overview.md) → [09-core-flows](09-core-flows.md) → [10-operations](10-operations.md) 순서로 읽는다.

## 설계

| 문서 | 내용 |
|---|---|
| [01-architecture](01-architecture.md) | 공개·관리자 이중 구조, 패키지와 계층, 화면 공통 조각 |
| [02-security](02-security.md) | 폼 로그인, 세션, 보안 헤더(CSP), 로그인 시도 제한 |
| [03-exception-handling](03-exception-handling.md) | POST는 flash 메시지, GET은 오류 화면으로 나누는 규칙 |
| [04-data-and-querydsl](04-data-and-querydsl.md) | 엔티티, 스키마 관리, QueryDSL 3파일 구조 |
| [05-file-upload](05-file-upload.md) | 사진·설교 파일 저장, 검증, 삭제 순서, Nginx 경로 |
| [06-cache](06-cache.md) | footer 조회 캐시, 커밋 뒤 비우기, 자기 호출 문제 |
| [07-deploy-and-ops](07-deploy-and-ops.md) | systemd, 배포 스크립트, 환경변수, 로그 |
| [08-overview](08-overview.md) | **한눈에 보기** — 시스템 구성도와 기능 지도 그림 두 장, 기술 스택 |
| [09-core-flows](09-core-flows.md) | 핵심 흐름 넷 — 화면 보기·새가족 등록·관리자 수정·배포 |
| [10-operations](10-operations.md) | **운영 정보** — 환경·계정·비밀값 자리·DB·서버 경로·자주 하는 일·문제 해결 (값은 적지 않는다) |

## 기록

| 문서 | 내용 |
|---|---|
| [improvements/](improvements/README.md) | 월별 개발 이력 |
| [INTERVIEW](INTERVIEW.md) | 면접 답변 정리 |

## 먼저 알아 둘 것

- 저장소 `church-website`는 공개다. 이 `docs/` 폴더는 git에 올리지 않고 비공개 `dev-notes`에만 모은다.
- 코드를 읽고 쓴 문서다. 실행해서 확인한 내용은 따로 밝혔다.
- 각 문서의 "알아 둘 한계"에는 코드와 명세가 다르거나 고칠 거리가 있는 곳을 적었다.