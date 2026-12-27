# 05. 파일 업로드

파일은 디스크에, DB에는 웹 주소만 저장한다. 파일 이름은 UUID로 새로 짓는다.

## 저장 위치

| 종류 | 웹 주소 | 개발 | 운영 |
|---|---|---|---|
| 사역 사진 | `/uploads/ministry/` | `{프로젝트}/uploads/ministry` | `/var/church/uploads/ministry` |
| 담임목사·섬기는 사람들 사진 | `/uploads/people/` | `{프로젝트}/uploads/people` | `/var/church/uploads/people` |
| 설교 영상·음성 | `/uploads/sermon/` | `{프로젝트}/uploads/sermon` | `/var/church/uploads/sermon` |

개발에서는 `WebMvcConfig`가 웹 주소를 폴더로 이어 준다. 운영에서는 Nginx가 `/uploads/`를 `/var/church/uploads/`에서 바로 내준다.
그래서 운영 경로는 반드시 이 아래여야 한다. 2026-10-18에 사람 사진 경로가 앱 폴더 기준이라 404가 났던 일이 있다.

## 검증

| 종류 | 확장자 | MIME |
|---|---|---|
| 사진 | jpg, jpeg, png, gif, webp | `image/jpeg` 등 목록과 정확히 일치 |
| 설교 | mp4, webm, mp3, m4a | `video/`나 `audio/`로 시작 |

설교 MIME을 넓게 보는 이유는 브라우저마다 m4a를 `audio/mp4`, `audio/x-m4a`로 다르게 보내서다.
mov는 받지 않는다. 아이폰 mov(HEVC)는 크롬에서 재생되지 않는다.

## 크기와 칸 수

| 설정 | 값 | 이유 |
|---|---|---|
| `max-file-size` | 100MB | 설교 영상 |
| `max-request-size` | 110MB | |
| `server.tomcat.max-part-count` | 30 | 기본값 10이면 `_csrf`까지 11칸인 설교 폼을 파일 크기와 상관없이 413으로 거절한다 |

## 삭제 순서

수정할 때는 DB 저장이 성공한 뒤 옛 파일을 지운다. DB 저장이 실패하면 새 파일이 남는 편이 옛 파일이 사라지는 것보다 낫다.
지울 때는 경로를 정규화한 뒤 업로드 폴더 안인지 확인한다. `../`로 다른 파일을 지우지 못한다.
삭제 중 IO 오류는 WARN 로그만 남기고 저장 흐름은 멈추지 않는다.

## 설교 미디어 한 칸

YouTube 주소와 업로드 파일 주소를 `Sermon.videoUrl` 한 칸에 담는다. `/uploads/sermon/`으로 시작하면 업로드 파일이다.

| 값 | 상세 화면 |
|---|---|
| YouTube 주소 | 11자리 영상 ID를 뽑아 iframe |
| mp4·webm | `<video>` |
| mp3·m4a | `<audio>` |

수정할 때 같은 방식으로 새 값을 넣지 않으면 기존 미디어를 유지한다. 방식을 바꾸는데 새 값이 없으면 거절한다.

## 알아 둘 한계

- 확장자와 브라우저가 보낸 MIME만 본다. 파일 내용은 검사하지 않는다.
- DB 저장 뒤 커밋이 실패하면, 이미 지운 옛 파일은 되돌릴 수 없다.
- 이미지 크기를 줄이지 않고 원본을 저장한다.
- 업로드 영상은 서버가 그대로 내준다. 동시에 많이 보면 서버 대역폭에 부담이 간다.