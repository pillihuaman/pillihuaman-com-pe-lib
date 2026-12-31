package pillihuaman.com.pe.lib.exception;

import jakarta.validation.ConstraintViolationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.core.config.Order;
import org.springframework.beans.TypeMismatchException;
import org.springframework.core.Ordered;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import pillihuaman.com.pe.lib.common.RespBase;
import pillihuaman.com.pe.lib.exception.bussiness.BusinessLogicException;
import pillihuaman.com.pe.lib.exception.bussiness.InsufficientStockException;
import pillihuaman.com.pe.lib.exception.bussiness.ResourceNotFoundException;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@ControllerAdvice
@EnableWebMvc
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CustomRestExceptionHandlerGeneric extends ResponseEntityExceptionHandler {

    private static final Logger apiLogger = LogManager.getLogger("ApiExceptionHandler");
    private static Logger logger = LogManager.getLogger();

    public static class HttpException extends RuntimeException {
        private HttpStatus httpStatus;
        public HttpException(HttpStatus httpStatus, String message) {
            super(message);
            this.httpStatus = httpStatus;
        }
        public HttpStatus getHttpStatus() { return httpStatus; }
    }

    private ResponseEntity<Object> buildResponse(HttpStatus httpStatus, String code,
                                                 List<String> messages, String traceId) {
        RespBase<Object> body = createErrorResponse(code, messages, traceId);
        return ResponseEntity.status(httpStatus).body((Object) body);
    }

    private ResponseEntity<Object> buildErrorResponse(HttpStatus httpStatus, String detail, String message) {
        ErrorResponseApiGeneric err = new ErrorResponseApiGeneric(httpStatus.value(), detail, message);
        return ResponseEntity.status(httpStatus).body((Object) err);
    }

    @Override
    protected ResponseEntity<Object> handleNoHandlerFoundException(NoHandlerFoundException ex,
                                                                   HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String error = "No handler found for " + ex.getBody().getDetail() + " " + ex.getRequestURL();
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getBody().getDetail(), error);
    }

    @Override
    protected ResponseEntity<Object> handleHttpRequestMethodNotSupported(HttpRequestMethodNotSupportedException ex,
                                                                         HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        StringBuilder builder = new StringBuilder();
        builder.append(ex.getMethod());
        builder.append(" method is not supported for this request. Supported methods are ");
        Set<HttpMethod> supportedHttpMethods = ex.getSupportedHttpMethods();
        if (supportedHttpMethods != null) {
            supportedHttpMethods.forEach(t -> builder.append(t).append(" "));
        }
        return buildErrorResponse(HttpStatus.METHOD_NOT_ALLOWED, ex.getBody().getDetail(), builder.toString());
    }

    @Override
    protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex,
                                                                     HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        StringBuilder builder = new StringBuilder();
        builder.append(ex.getContentType());
        builder.append(" media type is not supported. Supported media types are ");
        ex.getSupportedMediaTypes().forEach(t -> builder.append(t).append(" "));
        return buildErrorResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ex.getBody().getDetail(),
                builder.substring(0, builder.length() - 1));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
                                                                  HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        logger.error("HttpMessageNotReadableException");
        logger.error(ex.getMessage(), ex);
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage(),
                "La trama tiene un formato incorrecto");
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex,
                                                        HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String error = ex.getValue() + " value for " + ex.getPropertyName()
                + " should be of type " + ex.getRequiredType();
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), error);
    }

    @Override
    protected ResponseEntity<Object> handleMissingServletRequestPart(MissingServletRequestPartException ex,
                                                                     HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String error = ex.getRequestPartName() + " part is missing";
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getBody().getDetail(), error);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    protected ResponseEntity<Object> handleMethodArgumentTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                                      WebRequest request) {
        String name = "";
        Class<?> requiredType = ex.getRequiredType();
        if (requiredType != null) name = requiredType.getName();
        String error = ex.getName() + " should be of type " + name;
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), error);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    protected ResponseEntity<Object> handleConstraintViolation(ConstraintViolationException ex,
                                                               WebRequest request) {
        String traceId = UUID.randomUUID().toString();
        apiLogger.warn("[TraceID: {}] Error de validación por restricción.", traceId);
        List<String> errors = ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.toList());
        return buildResponse(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", errors, traceId);
    }

    @ExceptionHandler(UnprocessableEntityException.class)
    public ResponseEntity<Object> handleUnprocessableEntityException(UnprocessableEntityException ex) {
        return buildErrorResponse(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage(), ex.getMessage());
    }

    @ExceptionHandler(CreatedException.class)
    protected ResponseEntity<Object> handleCreatedException(CreatedException ex) {
        return buildErrorResponse(HttpStatus.CREATED, ex.getMessage(), ex.getMessage());
    }

    @ExceptionHandler({
            BusinessLogicException.class,
            InsufficientStockException.class,
            ResourceNotFoundException.class
    })
    public ResponseEntity<Object> handleBusinessExceptions(RuntimeException ex, WebRequest request) {
        HttpStatus status;
        String code;
        if (ex instanceof ResourceNotFoundException) {
            status = HttpStatus.NOT_FOUND;
            code = "RESOURCE_NOT_FOUND";
        } else if (ex instanceof InsufficientStockException) {
            status = HttpStatus.UNPROCESSABLE_ENTITY;
            code = "INSUFFICIENT_STOCK";
        } else {
            status = HttpStatus.UNPROCESSABLE_ENTITY;
            code = "BUSINESS_RULE_VIOLATION";
        }
        String traceId = UUID.randomUUID().toString();
        apiLogger.warn("[TraceID: {}] Excepción de negocio controlada: {} - {}",
                traceId, code, ex.getMessage());
        return buildResponse(status, code, List.of(ex.getMessage()), traceId);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String traceId = UUID.randomUUID().toString();
        apiLogger.warn("[TraceID: {}] Error de validación en la petición.", traceId);
        List<String> validationErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> "El campo '" + error.getField() + "' " + error.getDefaultMessage())
                .collect(Collectors.toList());
        return buildResponse(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", validationErrors, traceId);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleAllOtherExceptions(Exception ex, WebRequest request) {
        String traceId = UUID.randomUUID().toString();
        apiLogger.error("[TraceID: {}] Excepción inesperada del sistema.", traceId, ex);
        String userMessage = String.format(
                "Ocurrió un error inesperado en el servidor. Por favor, contacte a soporte e informe el siguiente código: %s",
                traceId);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR",
                List.of(userMessage), traceId);
    }

    private RespBase<Object> createErrorResponse(String code, List<String> messages, String traceId) {
        RespBase<Object> response = new RespBase<>();
        RespBase.Status status = new RespBase.Status();
        RespBase.Status.Error error = new RespBase.Status.Error();
        error.setCode(code);
        error.setMessages(messages);
        status.setSuccess(false);
        status.setError(error);
        response.setStatus(status);
        response.setTrace(new RespBase.Trace(traceId));
        response.setPayload(null);
        return response;
    }
}