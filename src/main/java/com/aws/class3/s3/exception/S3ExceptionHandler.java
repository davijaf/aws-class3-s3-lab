package com.aws.class3.s3.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.util.Map;

@RestControllerAdvice
public class S3ExceptionHandler {

    // Objeto inexistente (ex.: metadata de uma key que nao existe)
    @ExceptionHandler(NoSuchKeyException.class)
    public ResponseEntity<Map<String, String>> handleNoSuchKey(NoSuchKeyException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "Objeto nao encontrado no bucket"));
    }

    // Demais erros do S3 (ex.: 403 AccessDenied) - repassa o status real da AWS
    @ExceptionHandler(S3Exception.class)
    public ResponseEntity<Map<String, String>> handleS3(S3Exception ex) {
        int status = ex.statusCode() > 0 ? ex.statusCode() : 502;
        String detail = ex.awsErrorDetails() != null
                ? ex.awsErrorDetails().errorMessage()
                : ex.getMessage();
        return ResponseEntity.status(status)
                .body(Map.of("error", "Falha no S3: " + detail));
    }

    // Falha ao ler o arquivo enviado no upload
    @ExceptionHandler(IOException.class)
    public ResponseEntity<Map<String, String>> handleIO(IOException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", "Falha ao ler o arquivo: " + ex.getMessage()));
    }
}
