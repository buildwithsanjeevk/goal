package com.example.registrationmail.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.URL;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Utilities;
import software.amazon.awssdk.services.s3.model.GetUrlRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

class S3UploadServiceTests {

	@Test
	void uploadsUsingGeneratedKeyAndReturnsPublicObjectUrl() throws Exception {
		S3Client s3Client = mock(S3Client.class);
		S3Utilities s3Utilities = mock(S3Utilities.class);
		when(s3Client.utilities()).thenReturn(s3Utilities);
		when(s3Utilities.getUrl(any(GetUrlRequest.class)))
				.thenReturn(new URL("https://demo-bucket.s3.us-east-1.amazonaws.com/uploads/test.pdf"));
		var service = new S3UploadService(s3Client, "demo-bucket");
		var file = new MockMultipartFile(
				"file",
				"report.PDF",
				"application/pdf",
				"document".getBytes(StandardCharsets.UTF_8));

		S3UploadResponse response = service.upload(file);

		assertEquals("demo-bucket", response.bucket());
		assertTrue(response.key().matches("uploads/[0-9a-f-]{36}\\.pdf"));
		assertEquals(
				"https://demo-bucket.s3.us-east-1.amazonaws.com/uploads/test.pdf",
				response.url());
		assertEquals("application/pdf", response.contentType());
		assertEquals(file.getSize(), response.sizeBytes());
		verify(s3Client).putObject(any(PutObjectRequest.class), any(RequestBody.class));
	}

	@Test
	void rejectsEmptyFile() {
		var service = new S3UploadService(mock(S3Client.class), "demo-bucket");
		var file = new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0]);

		ResponseStatusException exception =
				assertThrows(ResponseStatusException.class, () -> service.upload(file));

		assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
	}

	@Test
	void reportsUnavailableWhenBucketIsNotConfigured() {
		var service = new S3UploadService(mock(S3Client.class), "");
		var file = new MockMultipartFile(
				"file",
				"report.txt",
				"text/plain",
				"document".getBytes(StandardCharsets.UTF_8));

		ResponseStatusException exception =
				assertThrows(ResponseStatusException.class, () -> service.upload(file));

		assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
	}
}
