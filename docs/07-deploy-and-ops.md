# 07. 배포와 운영

서버 한 대에서 systemd로 jar를 띄우고, 앞단의 Nginx가 요청과 업로드 파일을 받는다.

## 구성

```
브라우저 → Nginx(:80) ─┬─ /uploads/ → /var/church/uploads/
                       └─ 나머지   → Spring Boot(:8080) → MySQL
```

`server.forward-headers-strategy=framework`라 Nginx가 넘긴 `X-Forwarded-*` 헤더로 redirect 주소를 만든다.

## 배포 순서

| 단계 | 하는 일 |
|---|---|
| 1. 빌드 | IntelliJ에서 `./gradlew clean bootJar`. 결과는 `C:/deploy/app.jar`로 고정했다. `application-local.properties`는 jar에서 뺀다 |
| 2. 전송 | WSL에서 `deploy/deploy-wsl.sh`가 `scp`로 서버 홈에 올린다 |
| 3. 교체 | 기존 jar를 `app-prev.jar`로 남기고 새 jar로 바꾼 뒤 서비스를 재시작한다 |
| 4. 확인 | 5초마다 메인 주소를 불러 60초 안에 200이 나오면 성공이다. 실패하면 로그 보는 명령을 알려 준다 |

롤백은 `app-prev.jar`를 되돌리고 재시작한다. 스크립트가 끝날 때 명령을 보여 준다.

## systemd 서비스

| 설정 | 값과 이유 |
|---|---|
| 실행 계정 | 전용 계정 `church`. root로 돌리지 않는다 |
| 비밀값 | `/etc/church-website/env`(권한 600)를 `EnvironmentFile`로 읽는다 |
| MySQL 의존 | `Wants`. 예전 `Requires`는 MySQL이 자동 업데이트로 재시작할 때 앱까지 멈췄다 |
| 재시작 | 비정상 종료 10초 뒤. 5분에 5번 넘게 실패하면 멈춘다 |
| 종료 코드 | `SuccessExitStatus=143`. 재시작 때 SIGTERM 종료를 실패로 적지 않는다 |
| 격리 | `ProtectSystem=strict`, `ProtectHome`, `PrivateTmp`. 쓰기는 앱·업로드·로그 폴더만 |
| 메모리 | `-Xms256m -Xmx512m` |

## 설정과 비밀값

| 값 | 로컬 | 운영 |
|---|---|---|
| `DB_USERNAME`, `DB_PASSWORD` | `application-local.properties`(git 제외) | 서버 env 파일 |
| `KAKAO_MAP_API_KEY` | 같음 | 같음. 카카오 개발자 콘솔에서 도메인을 제한한다 |
| 업로드 경로 | 프로젝트 아래 `uploads/` | `/var/church/uploads/` |

2026-08-06에 git 이력에 남아 있던 DB 비밀번호와 카카오맵 키를 `git filter-repo`로 지우고 force push했다.
그 전 커밋 해시는 모두 바뀌었다. DB 비밀번호는 교체했다.

## 로그

| 환경 | 출력 |
|---|---|
| 로컬 | 콘솔, DEBUG |
| 운영 | `/var/log/church/app.log`, INFO. 날짜별로 압축해 30일 보관. systemd journal에도 남는다 |

`RequestLoggingInterceptor`가 정적 파일을 뺀 모든 요청을 `[IP] METHOD URI → 상태 (ms)`로 남긴다.

## 알아 둘 한계

- `init_server.sh`는 서비스 이름을 `church`로 등록하고 sudo 권한도 `systemctl restart church`에 준다. 실제 서비스 파일은 `church-website.service`라 이름이 맞지 않는다. 처음 세팅할 때 손으로 고쳐야 했을 가능성이 크다.
- 배포 확인은 HTTP로 메인 화면만 본다. DB 연결이 끊겨도 메인이 200이면 성공으로 본다.
- 서버 주소와 키 파일 경로가 `deploy-wsl.sh`에 적혀 있다. 공개 저장소이므로 환경변수로 빼는 편이 낫다.
- 빌드 결과 경로 `C:/deploy`가 `build.gradle`에 고정돼 있어 다른 PC나 CI에서는 그대로 쓸 수 없다.