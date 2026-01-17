
package com.Nexustart.Naxi_chat_service.common.global;

import com.google.genai.errors.ClientException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 400 - Bad JSON or unreadable input
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorBody> handleBadJson(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(
                new ErrorBody(
                        "INVALID_REQUEST_BODY",
                        "Invalid request",
                        "The request body is malformed or unreadable."
                )
        );
    }

    // 415 - Wrong media type (very common for your meta/file upload)
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorBody> handleMedia(HttpMediaTypeNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(
                new ErrorBody(
                        "UNSUPPORTED_MEDIA_TYPE",
                        "Unsupported media type",
                        "Use 'multipart/form-data' for uploads or 'application/json' for JSON requests."
                )
        );
    }

    // Missing multipart part (file or meta)
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorBody> handleMissingPart(MissingServletRequestPartException ex) {
        return ResponseEntity.badRequest().body(
                new ErrorBody(
                        "MISSING_PART",
                        "Missing form-data part",
                        "Required part '" + ex.getRequestPartName() + "' is missing."
                )
        );
    }

    // Google GenAI (File Search, Metadata Filter errors)
    @ExceptionHandler(ClientException.class)
    public ResponseEntity<ErrorBody> handleGenAiError(ClientException ex) {
        return ResponseEntity.badRequest().body(
                new ErrorBody(
                        "GENAI_CLIENT_ERROR",
                        "Invalid File Search request",
                        ex.getMessage()
                )
        );
    }

    // Fallback - any other errors
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorBody> handleOther(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                new ErrorBody(
                        "INTERNAL_ERROR",
                        "Unexpected error",
                        ex.getMessage()
                )
        );
    }
}
