package com.aws.class3.s3.controller;

import com.aws.class3.s3.service.S3Service;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

import java.io.IOException;

@RestController
@RequestMapping("/s3")
public class S3Controller {

    private final S3Service service;

    public S3Controller(S3Service service) {
        this.service = service;
    }

    // Upload. Ex: POST /s3/upload (form-data: file) - prefix opcional
    @PostMapping("/upload")
    public ResponseEntity<String> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "prefix", required = false) String prefix
    ) throws IOException {
        service.upload(file, prefix);
        return ResponseEntity.ok("Upload realizado com sucesso");
    }

    // Lista objetos/pastas. Ex: GET /s3/objects  ou  /s3/objects?prefix=Aula-Java/
    @GetMapping("/objects")
    public ResponseEntity<S3Service.ListResult> objects(
            @RequestParam(value = "prefix", required = false) String prefix
    ) {
        return ResponseEntity.ok(service.list(prefix));
    }

    // Abre/exibe o conteudo do objeto no browser (inline).
    // Ex: GET /s3/file?key=aula-java/lab-s3-demo.txt
    @GetMapping("/file")
    public ResponseEntity<InputStreamResource> file(@RequestParam("key") String key) {
        ResponseInputStream<GetObjectResponse> stream = service.getObject(key);
        GetObjectResponse meta = stream.response();

        String contentType = meta.contentType() != null
                ? meta.contentType()
                : MediaType.APPLICATION_OCTET_STREAM_VALUE;
        String filename = key.contains("/")
                ? key.substring(key.lastIndexOf('/') + 1)
                : key;

        ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"");
        if (meta.contentLength() != null) {
            builder.contentLength(meta.contentLength());
        }
        return builder.body(new InputStreamResource(stream));
    }

    // Metadados do objeto. Ex: GET /s3/metadata?key=arquivo.pdf
    @GetMapping("/metadata")
    public ResponseEntity<MetadataResponse> metadata(@RequestParam("key") String key) {
        HeadObjectResponse meta = service.getMetadata(key);
        return ResponseEntity.ok(new MetadataResponse(
                key,
                meta.contentLength(),
                meta.contentType(),
                meta.lastModified() != null ? meta.lastModified().toString() : null,
                meta.eTag()
        ));
    }

    public record MetadataResponse(
            String key,
            Long sizeBytes,
            String contentType,
            String lastModified,
            String eTag
    ) {}
}
