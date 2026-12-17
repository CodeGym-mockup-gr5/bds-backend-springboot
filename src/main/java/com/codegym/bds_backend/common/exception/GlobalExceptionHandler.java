package com.codegym.bds_backend.common.exception;

import com.codegym.bds_backend.common.response.ApiResponse;
import com.codegym.bds_backend.nhatky.HanhDongNhatKy;
import com.codegym.bds_backend.nhatky.NhatKyEvent;
import com.codegym.bds_backend.common.response.FieldErrorItem;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationEventPublisherAware;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler implements ApplicationEventPublisherAware {
    private static final String MSG_INVALID = "Dữ liệu không hợp lệ";
    private static final String MSG_INVALID_VALUE = "Giá trị không hợp lệ";

    private ApplicationEventPublisher eventPublisher;

    @Override
    public void setApplicationEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
        this.eventPublisher = applicationEventPublisher;
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException e, HttpServletRequest request) {
        if (e.getStatus().is5xxServerError()) {
            log.error("Lỗi hệ thống khi xử lý nghiệp vụ: {}", e.getMessage(), e);
            publishLoiHeThong(e, request);
        }
        return build(e.getStatus(), e.getMessage(), e.getErrors());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleBodyValidation(MethodArgumentNotValidException e) {
        List<FieldErrorItem> errors = e.getBindingResult().getFieldErrors().stream()
                .map(f -> new FieldErrorItem(
                        f.getField(), f.isBindingFailure() ? MSG_INVALID_VALUE : f.getDefaultMessage()))
                .toList();
        String message = errors.isEmpty() ? MSG_INVALID : errors.get(0).message();
        return build(HttpStatus.BAD_REQUEST, message, errors);
    }

    @ExceptionHandler({HandlerMethodValidationException.class, ConstraintViolationException.class})
    public ResponseEntity<ApiResponse<Void>> handleParamValidation(Exception e) {
        return build(HttpStatus.BAD_REQUEST, MSG_INVALID, null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        List<FieldErrorItem> errors = List.of(new FieldErrorItem(e.getName(), MSG_INVALID_VALUE));
        return build(HttpStatus.BAD_REQUEST, MSG_INVALID_VALUE, errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadable(HttpMessageNotReadableException e) {
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu gửi lên không đúng định dạng", null);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleUploadTooLarge(MaxUploadSizeExceededException e) {
        return build(HttpStatus.BAD_REQUEST, "Tệp tin không hợp lệ", null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleIntegrity(DataIntegrityViolationException e) {
        log.debug("Vi phạm ràng buộc dữ liệu: {}", e.getMostSpecificCause().getClass().getSimpleName());
        return build(HttpStatus.CONFLICT, "Dữ liệu đã tồn tại hoặc vi phạm ràng buộc", null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleDenied(AccessDeniedException e, HttpServletRequest request) {
        log.warn("Từ chối truy cập 403: {} {}", request.getMethod(), request.getRequestURI());
        return build(HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện chức năng này", null);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthentication(
            AuthenticationException e, HttpServletRequest request) {
        log.warn("Chưa xác thực 401: {} {}", request.getMethod(), request.getRequestURI());
        return build(HttpStatus.UNAUTHORIZED, "Vui lòng đăng nhập", null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResource(NoResourceFoundException e) {
        return build(HttpStatus.NOT_FOUND, "Không tìm thấy đường dẫn", null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        return build(HttpStatus.METHOD_NOT_ALLOWED, "Phương thức không được hỗ trợ", null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception e, HttpServletRequest request) {
        log.error("Lỗi hệ thống không mong đợi", e);
        publishLoiHeThong(e, request);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Hệ thống gặp lỗi, vui lòng thử lại sau", null);
    }

    private void publishLoiHeThong(Exception e, HttpServletRequest request) {
        if (eventPublisher == null) {
            return;
        }
        try {
            eventPublisher.publishEvent(NhatKyEvent.ofNguoiDungHienTai(HanhDongNhatKy.LOI_HE_THONG, null, null,
                    request.getMethod() + " " + request.getRequestURI() + " " + e.getClass().getSimpleName()));
        } catch (RuntimeException loiGhiNhatKy) {
            log.error("Không ghi được nhật ký lỗi hệ thống: {}", loiGhiNhatKy.getMessage());
        }
    }

    private static ResponseEntity<ApiResponse<Void>> build(
            HttpStatus status, String message, List<FieldErrorItem> errors) {
        return ResponseEntity.status(status).body(ApiResponse.error(message, errors));
    }
}
