# 10. 운영 정보

이 문서 하나로 사이트를 띄우고 고치고 되돌릴 수 있게 운영에 필요한 자리와 명령을 모았다.

**비밀번호·키 값은 여기에 적지 않는다.** 저장소 `church-website`가 공개라 적는 순간 누구나 본다.
값이 어디 있는지와 누가 가지고 있는지만 적는다. 실제 값은 비밀번호 관리자에 따로 둔다.

## 1. 환경

| 환경 | 어디서 | 프로필 | DB | 업로드 폴더 |
|---|---|---|---|---|
| 로컬 | 개발 PC, IntelliJ 실행 설정 | 기본 + `local`(실행 설정이 켠다) | 로컬 MySQL `church_db` | 프로젝트 아래 `uploads/` |
| 테스트 | `gradlew test` | 테스트 설정 | H2 메모리(MySQL 모드), 매번 새로 | 임시 |
| 운영 | AWS EC2 t4g.small(서울, Ubuntu) | `prod` | 같은 서버의 MySQL `church_db` | `/var/church/uploads/` |

운영 서버 주소, SSH 계정, 키 파일 이름은 `deploy/deploy-wsl.sh` 맨 위 설정 칸에 있다.

## 2. 계정

| 계정 | 용도 | 어디서 만들고 고치나 |
|---|---|---|
| 사이트 관리자 | `/login`으로 관리자 화면에 들어간다. 모두 `ROLE_ADMIN` | 관리자 화면의 계정 메뉴. 첫 계정은 화면이 없어 아래 4절대로 SQL로 넣는다 |
| DB 앱 계정 | 앱이 `church_db`에 붙는 계정 | MySQL에서 만든다. 값은 `DB_USERNAME`·`DB_PASSWORD` |
| DB root | MySQL 관리 | 서버에서 `sudo mysql`로 들어간다 |
| 서버 실행 계정 `church` | systemd가 앱을 이 계정으로 돌린다. 로그인용이 아니다 | `deploy/init_server.sh`가 만든다 |
| SSH `ubuntu` | 배포·점검 | AWS 콘솔의 키 페어. 키 파일은 개발 PC `~/.ssh/`(WSL)에만 둔다 |
| AWS | EC2·보안 그룹·요금 | AWS 콘솔 |
| 카카오 개발자 | 지도 JS 키, 허용 도메인 | 카카오 개발자 콘솔 |
| 도메인 등록업체 | A 레코드를 EC2 공인 IP에 연결 | 등록업체 관리 화면 |
| GitHub | 저장소 `church-website`(공개) | GitHub |

## 3. 비밀값

| 이름 | 하는 일 | 로컬 | 운영 | 비우면 |
|---|---|---|---|---|
| `DB_USERNAME`, `DB_PASSWORD` | DB 접속 | `application-local.properties`(git 제외) | `/etc/church-website/env`(권한 600) | 앱이 뜨지 않는다 |
| `KAKAO_MAP_API_KEY` | 오시는 길 지도 | 같음 | 같음 | 지도만 안 나온다 |
| HTTPS 인증서 | Let's Encrypt | 없음 | 서버의 certbot이 관리, 자동 갱신 | 브라우저가 경고를 띄운다 |

카카오 키는 브라우저에 그대로 보이는 JS 키다. 그래서 카카오 개발자 콘솔에서 허용 도메인을 막아 지킨다.
2026-08-06에 git 이력의 옛 비밀값을 지웠고 DB 비밀번호를 바꿨다. 그 전 커밋 해시는 모두 바뀌었다.

## 4. DB

| 항목 | 값 |
|---|---|
| 종류 | MySQL, 앱과 같은 서버(`localhost:3306`) |
| 스키마 | `church_db`, 표 14개(엔티티와 같은 수) |
| 스키마 관리 | 로컬 `ddl-auto=update`, 운영 `validate`. 운영 표는 사람이 SQL로 고친다 |
| 바꾼 SQL | `docs/sql/`에 남긴다(예: `2026-12-15-site-menu.sql`). 그 전 변경은 남아 있지 않다 |
| 백업 | **없다.** 가장 큰 위험이다. 아래 「남은 일」 참고 |

운영 DB에 들어가는 명령이다.

```bash
ssh -i ~/.ssh/<키 파일> ubuntu@<서버 주소>
sudo mysql church_db
```

첫 관리자 계정은 BCrypt 해시를 만들어 넣는다. 비밀번호는 8자 이상, 대문자·소문자·숫자를 하나씩 넣는다.

```sql
INSERT INTO users (username, password, role, created_at)
VALUES ('<아이디>', '<BCrypt 해시>', 'ROLE_ADMIN', NOW());
```

`users` 표에 다른 필수 칸이 생겼으면 `User` 엔티티를 보고 함께 채운다.

## 5. 서버의 자리

| 자리 | 경로 |
|---|---|
| 앱 jar | `/opt/church-website/app.jar`, 직전 판은 `app-prev.jar` |
| 서비스 | `church-website.service`(systemd), `--spring.profiles.active=prod`, 메모리 256~512MB |
| 비밀값 | `/etc/church-website/env` |
| 업로드 | `/var/church/uploads/{ministry,people,sermon}`. Nginx가 `/uploads/`로 바로 내준다 |
| 로그 | `/var/log/church/app.log`(날짜별 압축, 30일), systemd journal |
| Nginx | 443·80을 받아 8080으로 넘긴다. HTTPS는 여기서 푼다 |

업로드 폴더는 DB와 짝이다. DB만 되살리고 이 폴더를 잃으면 사진·설교 파일이 깨진다.

## 6. 자주 하는 일

| 하는 일 | 명령 |
|---|---|
| 로컬 실행 | IntelliJ 실행 버튼. `bootRun`은 `local`을 켜지 않으니 `--args='--spring.profiles.active=local'`을 붙인다 |
| 테스트 | `.\gradlew.bat test` |
| 배포 | IntelliJ에서 `gradlew clean bootJar` → WSL에서 `bash deploy/deploy-wsl.sh` |
| 상태 보기 | `sudo systemctl status church-website` |
| 로그 보기 | `sudo journalctl -u church-website -n 200` 또는 `tail -f /var/log/church/app.log` |
| 재시작 | `sudo systemctl restart church-website` |
| 롤백 | `sudo mv /opt/church-website/app-prev.jar /opt/church-website/app.jar` 뒤 재시작 |
| 인증서 갱신 확인 | `sudo certbot renew --dry-run` |

## 7. 문제가 생기면

| 증상 | 먼저 볼 곳 |
|---|---|
| 사이트가 안 열린다 | `systemctl status church-website`, 그다음 `systemctl status nginx` |
| 배포 뒤 앱이 안 뜬다 | journal에서 `validate` 오류를 찾는다. 엔티티와 운영 표가 다르면 뜨지 않는다. 표를 SQL로 맞추거나 롤백한다 |
| 지도가 안 나온다 | 브라우저 콘솔의 CSP 오류. 카카오가 스크립트 주소를 바꾸면 `SecurityConfig`의 CSP에 더한다 |
| 사진이 404 | 파일이 `/var/church/uploads/` 아래 있는지 본다. 그 밖에 두면 Nginx가 못 찾는다 |
| 설교 업로드가 413 | 100MB를 넘었거나 폼 칸이 30개를 넘었다 |
| 관리자 로그인이 계속 막힌다 | 잠금 기록은 메모리에만 있다. 15분을 기다리거나 앱을 재시작한다 |
| 저장했는데 footer가 그대로 | DB를 직접 고쳤으면 캐시 만료까지 최대 10분 걸린다 |

## 남은 일

- DB 백업이 없다. `mysqldump`를 매일 돌리고 업로드 폴더와 함께 서버 밖(S3 등)에 둔다.
- 첫 관리자 계정을 만드는 화면이나 스크립트가 없다.
- 운영 표를 바꾼 SQL을 모두 `docs/sql/`에 남기지는 않았다. Flyway 같은 도구로 옮기면 서버를 새로 세우기 쉽다.
- 서버 주소와 키 파일 이름이 공개 저장소의 `deploy-wsl.sh`에 적혀 있다. 환경변수로 빼는 편이 낫다.
