package com.church.website.config;

import com.church.website.exception.EntityNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.catalina.connector.ClientAbortException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 전역 예외 핸들러
 *
 * BaseController.run()과 역할 분담:
 *   - run()       : POST 핸들러 내부에서 발생하는 예외 → flash 메시지 + redirect 처리
 *   - 이 클래스   : GET 핸들러(상세 조회 등)나 run() 밖에서 발생하는 예외 → 에러 페이지 렌더링
 */
@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    // 존재하지 않는 데이터 접근 (예: /admin/notices/edit/9999)
    @ExceptionHandler(EntityNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleEntityNotFound(EntityNotFoundException ex, Model model) {
        model.addAttribute("message", ex.getMessage());
        return "error/404";
    }

    // 없는 주소나 업로드 파일 요청. 아래 Exception 처리로 넘어가면 500 화면과 ERROR 로그가 남는다
    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNoResource(NoResourceFoundException ex) {
        log.debug("없는 주소 요청: {}", ex.getResourcePath());
        return "error/404";
    }

    // 동영상 스트리밍 중 클라이언트가 연결을 끊은 경우 — 정상 현상, 무시
    @ExceptionHandler(ClientAbortException.class)
    public void handleClientAbort(ClientAbortException ex) {
        log.debug("클라이언트 연결 끊김 (정상): {}", ex.getMessage());
    }

    // 예상치 못한 모든 예외의 최후 방어선. 잘못 보낸 요청(405, 빠진 값 등)은 4xx로 답하고 ERROR 로그를 남기지 않는다
    @ExceptionHandler(Exception.class)
    public String handleException(Exception ex, Model model, HttpServletResponse response) {
        int status = clientErrorStatus(ex);
        if (status > 0) {
            log.debug("잘못된 요청 {}: {}", status, ex.getMessage());
            response.setStatus(status);
            model.addAttribute("status", status);
            model.addAttribute("message", clientErrorMessage(status));
            return "error/4xx";
        }
        log.error("처리되지 않은 예외 발생", ex);
        response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
        model.addAttribute("message", "서버 오류가 발생했습니다.");
        return "error/500";
    }

    /** 사용자가 잘못 보낸 요청이면 그 상태 코드를, 아니면 0을 돌려준다. */
    static int clientErrorStatus(Exception ex) {
        if (ex instanceof ErrorResponse er && er.getStatusCode().is4xxClientError()) {
            return er.getStatusCode().value();
        }
        if (ex instanceof MaxUploadSizeExceededException) return HttpStatus.CONTENT_TOO_LARGE.value();
        if (ex instanceof TypeMismatchException) return HttpStatus.BAD_REQUEST.value();
        return 0;
    }

    private static String clientErrorMessage(int status) {
        return switch (status) {
            case 405 -> "지원하지 않는 요청 방식입니다.";
            case 413 -> "올린 파일이 너무 큽니다.";
            default -> "요청 값이 올바르지 않습니다.";
        };
    }
}
