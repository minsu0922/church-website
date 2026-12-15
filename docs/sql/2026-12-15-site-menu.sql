-- 사이트 메뉴 표. 운영(ddl-auto=validate)은 배포 전에 이 파일을 한 번 실행한다.
-- 개발 DB는 JPA가 표를 만들므로 INSERT 부분만 실행한다.

CREATE TABLE IF NOT EXISTS site_menu (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    name          VARCHAR(50)  NOT NULL,
    url           VARCHAR(255) NOT NULL,
    parent_id     BIGINT       NULL,
    display_order INT          NOT NULL,
    is_active     BIT          NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 지금 사이트에 있던 메뉴 그대로 (id를 고정해 하위 메뉴가 상위 id를 가리키게 한다)
INSERT INTO site_menu (id, name, url, parent_id, display_order, is_active, created_at) VALUES
 (1, '교회소개',    '/about/church',       NULL, 0, 1, NOW()),
 (2, '교회소개',    '/about/church',       1,    0, 1, NOW()),
 (3, '담임목사',    '/about/pastor',       1,    1, 1, NOW()),
 (4, '교역자 소개', '/about/staff',        1,    2, 1, NOW()),
 (5, '사역소개',    '/ministry',           NULL, 1, 1, NOW()),
 (6, '예배안내',    '/worship/schedule',   NULL, 2, 1, NOW()),
 (7, '예배 시간표', '/worship/schedule',   6,    0, 1, NOW()),
 (8, '부서별 안내', '/worship/department', 6,    1, 1, NOW()),
 (9, '설교 동영상', '/sermon',             NULL, 3, 1, NOW()),
 (10, '공지사항',   '/notice/list',        NULL, 4, 1, NOW()),
 (11, '오시는 길',  '/location',           NULL, 5, 1, NOW());
