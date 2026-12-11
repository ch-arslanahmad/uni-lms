package com.unilms.backend.service;

import java.io.InputStream;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Object;

@Service
@RequiredArgsConstructor
public class StorageService {

    private final S3Client s3Client;

    @Value("${app.storage.bucket}")
    private String bucket;

    public void put(
        String key,
        InputStream input,
        long contentLength,
        String contentType
    ) {
        s3Client.putObject(
            PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(contentType)
                .contentLength(contentLength)
                .build(),
            RequestBody.fromInputStream(input, contentLength)
        );
    }

    public ResponseInputStream<GetObjectResponse> get(String key) {
        try {
            return s3Client.getObject(
                GetObjectRequest.builder().bucket(bucket).key(key).build()
            );
        } catch (NoSuchKeyException ex) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Stored object not found",
                ex
            );
        }
    }

    public void delete(String key) {
        s3Client.deleteObject(
            DeleteObjectRequest.builder().bucket(bucket).key(key).build()
        );
    }

    public List<S3Object> listObjects() {
        return s3Client
            .listObjectsV2Paginator(
                ListObjectsV2Request.builder().bucket(bucket).build()
            )
            .contents()
            .stream()
            .toList();
    }
}
