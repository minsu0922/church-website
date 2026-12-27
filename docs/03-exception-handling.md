# 03. 예외 처리

POST는 flash 메시지를 담아 되돌려 보내고, GET은 오류 화면을 그린다. 화면을 그리는 사이트라 JSON 응답 형식은 없다.

| 요청 | 받는 곳 | 결과 |
|---|---|---|
| 관리자 POST | `BaseController.run()` | 예외가 나면 flash 메시지를 담아 지정한 주소로 redirect |
| 새가족 등록 POST | `BaseController.runWithModel()` | 같은 화면을 다시 그려 입력값을 남긴다 |
| GET 등 그 밖 | `GlobalExceptionHandler` | 404나 500 화면 |

## `run()`이 예외를 나누는 법

| 예외 | 사용자에게 보이는 말 | 로그 |
|---|---|---|
| `IllegalArgumentException` | 예외 메시지 그대로. 서비스가 일부러 던진 규칙 위반이다(비밀번호 불일치, 중복 아이디, 파일 형식) | 남기지 않는다 |
| 그 밖의 `Exception` | "처리 중 오류가 발생했습니다." | ERROR로 남긴다 |

서비스에서 사용자에게 보일 오류는 `IllegalArgumentException`으로 던진다. 다른 예외를 쓰면 일반 문구로 바뀐다.

## `GlobalExceptionHandler`

| 예외 | 응답 |
|---|---|
| `EntityNotFoundException` | 404 화면에 예외 메시지 |
| `NoResourceFoundException` | 404 화면. 없는 주소와 없는 업로드 파일 |
| `ClientAbortException` | 아무것도 하지 않는다. 영상 재생 중 사용자가 창을 닫은 경우다 |
| 그 밖의 `Exception` | 500 화면, ERROR 로그 |

2026-10-18 전에는 없는 주소도 500 화면과 ERROR 로그를 남겼고, 오류 화면이 200 상태로 나갔다. 지금은 실제 상태 코드로 답한다(`NotFoundPageTest`).

## 알아 둘 한계

- `runWithModel()`은 모든 예외를 일반 문구로 바꾼다. 새가족 폼의 형식 오류도 "처리 중 오류가 발생했습니다"로 보인다.
- `run()`은 `IllegalArgumentException`을 로그에 남기지 않는다. 같은 규칙 위반이 반복돼도 서버에서는 보이지 않는다.