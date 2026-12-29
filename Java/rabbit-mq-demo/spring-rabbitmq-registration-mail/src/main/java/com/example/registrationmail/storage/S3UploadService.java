package com.example.registrationmail.storage;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetUrlRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Service
public class S3UploadService {

	private final S3Client s3Client;
	private final String bucket;

	public S3UploadService(S3Client s3Client, @Value("${app.s3.bucket}") String bucket) {
		this.s3Client = s3Client;
		this.bucket = bucket;
	}

	public S3UploadResponse upload(MultipartFile file) {
		if (bucket.isBlank()) {
			throw new ResponseStatusException(
					HttpStatus.SERVICE_UNAVAILABLE,
					"S3 upload is not configured; set AWS_S3_BUCKET");
		}
		if (file.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Uploaded file must not be empty");
		}

		String key = "uploads/" + UUID.randomUUID() + extension(file.getOriginalFilename());
		String contentType = file.getContentType() == null || file.getContentType().isBlank()
				? "application/octet-stream"
				: file.getContentType();

		try (InputStream inputStream = file.getInputStream()) {
			s3Client.putObject(
					PutObjectRequest.builder()
							.bucket(bucket)
							.key(key)
							.contentType(contentType)
							.build(),
					RequestBody.fromInputStream(inputStream, file.getSize()));
		} catch (IOException exception) {
			throw new IllegalStateException("Could not read uploaded file", exception);
		}

		String url = s3Client.utilities()
				.getUrl(GetUrlRequest.builder().bucket(bucket).key(key).build())
				.toExternalForm();
		return new S3UploadResponse(bucket, key, url, contentType, file.getSize());
	}

	private String extension(String originalFilename) {
		if (originalFilename == null) {
			return "";
		}

		int extensionStart = originalFilename.lastIndexOf('.');
		if (extensionStart < 0) {
			return "";
		}

		String extension = originalFilename.substring(extensionStart);
		return extension.matches("\\.[A-Za-z0-9]{1,10}")
				? extension.toLowerCase(Locale.ROOT)
				: "";
	}
}
