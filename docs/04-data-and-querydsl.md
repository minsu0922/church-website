# 04. 데이터와 QueryDSL

MySQL `church_db`에 엔티티 13개를 둔다. 스키마는 개발에서 JPA가 만들고, 운영에서는 손대지 않는다.

## 엔티티

| 묶음 | 엔티티 |
|---|---|
| 콘텐츠 | `Notice`(공지, 팝업 기간), `Sermon`(설교), `Bulletin`(주보), `MinistryPhoto`(사역 사진), `MainImage`(메인 슬라이드) |
| 교회 정보 | `ChurchInfo`, `Pastor`, `StaffMember`, `WorshipSchedule`, `Department`, `Location` |
| 사람 | `NewFamily`(새가족), `User`(관리자) |

`createdAt`·`updatedAt`은 `@PrePersist`·`@PreUpdate`로 채운다. 엔티티는 Lombok `@Data`를 쓴다.

## 스키마 관리

| 환경 | `ddl-auto` | 뜻 |
|---|---|---|
| 개발 | `update` | 엔티티에 맞춰 테이블을 고친다 |
| 운영 | `validate` | 엔티티와 테이블이 다르면 앱이 뜨지 않는다 |
| 테스트 | `create-drop` | H2 메모리 DB(MySQL 모드)를 매번 새로 만든다 |

운영 스키마는 사람이 SQL로 고친다. 그래서 설교 파일 업로드를 넣을 때 새 컬럼 없이
기존 `videoUrl`에 `/uploads/sermon/` 경로를 담았다(05 참고).

## QueryDSL 3파일 구조

검색 조건이 바뀌는 공지·새가족·설교는 저장소를 셋으로 나눈다.

```
NoticeRepositoryCustom   검색 메서드 선언
NoticeRepositoryImpl     JPAQueryFactory로 구현. 이름이 "Impl"로 끝나야 스프링이 찾는다
NoticeRepository         JpaRepository + NoticeRepositoryCustom
```

조건은 `BooleanBuilder`에 값이 있을 때만 `and`로 붙인다. 조건이 없으면 전체를 조회한다.

| 저장소 | 조건 |
|---|---|
| 공지 | 제목 키워드, 팝업 여부. 목록과 페이지 버전 둘 다 있다 |
| 새가족 | 이름 키워드, 확인 여부, 페이지 |
| 설교 | 성경 본문(대소문자 무시), 페이지 |

## 그 밖의 쿼리

| 쿼리 | 방식 |
|---|---|
| 노출 중인 팝업 | `@Query`. `popup = true`이고 지금이 시작·종료 일시 사이 |
| 이전글·다음글 | `@Query`에 `Pageable`로 1건 |
| 조회수 증가 | `@Modifying` UPDATE 한 번. 엔티티를 읽지 않는다 |
| 메인 최신 공지 | 메서드 이름 쿼리 `findTop3ByOrderByCreatedAtDesc` |

## 알아 둘 한계

- 팝업 쿼리는 시작·종료 일시가 `null`이면 노출하지 않는다. 엔티티 주석은 "null이면 즉시 표시·무기한"이라고 적어 서로 다르다.
- 같은 글을 두 관리자가 동시에 고치면 나중에 저장한 쪽이 이긴다. 낙관적 잠금이 없다.
- 누가 언제 무엇을 바꿨는지 남기는 기록이 없다.
- 운영 스키마를 바꾼 SQL이 저장소에 없다. 서버를 새로 만들면 테이블을 다시 맞추기 어렵다. Flyway 같은 도구로 남기는 편이 안전하다.