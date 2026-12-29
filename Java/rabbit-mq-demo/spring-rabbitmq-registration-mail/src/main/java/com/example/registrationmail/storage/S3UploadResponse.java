package com.example.registrationmail.storage;

public record S3UploadResponse(String bucket, String key, String url, String contentType, long sizeBytes) {
}
