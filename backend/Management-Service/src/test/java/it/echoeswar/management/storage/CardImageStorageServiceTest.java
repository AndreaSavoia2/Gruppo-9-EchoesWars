package it.echoeswar.management.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardImageStorageServiceTest {

    @Mock
    private S3Client s3Client;

    private CardImageStorageService service;

    @BeforeEach
    void setUp() {
        S3StorageProperties properties = new S3StorageProperties(
                "http://localhost:9000",
                "us-east-1",
                "test-access",
                "test-secret",
                "echoeswar-cards",
                "https://cdn.echoeswar.test",
                2_000_000L
        );
        service = new CardImageStorageService(s3Client, properties);
    }

    @Test
    void uploadNormalizesCodeAndUploadsWebP() throws Exception {
        MultipartFile image = validImage(4);

        String url = service.upload("dom/01 card", image);

        assertEquals(
                "https://cdn.echoeswar.test/images/illustrations/DOM-01-CARD.webp",
                url
        );

        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(requestCaptor.capture(), any(RequestBody.class));
        PutObjectRequest request = requestCaptor.getValue();
        assertEquals("echoeswar-cards", request.bucket());
        assertEquals("images/illustrations/DOM-01-CARD.webp", request.key());
        assertEquals("image/webp", request.contentType());
        assertEquals(4L, request.contentLength());
    }

    @Test
    void uploadRejectsNullOrEmptyImage() {
        assertThrows(IllegalArgumentException.class,
                () -> service.upload("DOM01", null));

        MultipartFile empty = org.mockito.Mockito.mock(MultipartFile.class);
        when(empty.isEmpty()).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> service.upload("DOM01", empty));

        verify(s3Client, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    void uploadRejectsOversizedImage() throws Exception {
        MultipartFile image = org.mockito.Mockito.mock(MultipartFile.class);
        when(image.isEmpty()).thenReturn(false);
        when(image.getSize()).thenReturn(2_000_001L);

        assertThrows(IllegalArgumentException.class,
                () -> service.upload("DOM01", image));

        verify(s3Client, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    void uploadRejectsUnsupportedContentType() throws Exception {
        MultipartFile image = org.mockito.Mockito.mock(MultipartFile.class);
        when(image.isEmpty()).thenReturn(false);
        when(image.getSize()).thenReturn(100L);
        when(image.getContentType()).thenReturn("image/png");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.upload("DOM01", image)
        );

        assertEquals("Only WebP images are supported.", exception.getMessage());
        verify(s3Client, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    void uploadWrapsInputStreamFailureAsIllegalStateException() throws Exception {
        MultipartFile image = org.mockito.Mockito.mock(MultipartFile.class);
        when(image.isEmpty()).thenReturn(false);
        when(image.getSize()).thenReturn(100L);
        when(image.getContentType()).thenReturn("image/webp");
        when(image.getInputStream()).thenThrow(new IOException("stream unavailable"));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.upload("DOM01", image)
        );

        assertEquals("The card image could not be uploaded.", exception.getMessage());
        assertEquals(IOException.class, exception.getCause().getClass());
    }

    @Test
    void deleteRemovesObjectForMatchingPublicUrl() {
        service.delete("https://cdn.echoeswar.test/images/illustrations/DOM01.webp");

        ArgumentCaptor<DeleteObjectRequest> captor = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3Client).deleteObject(captor.capture());
        assertEquals("echoeswar-cards", captor.getValue().bucket());
        assertEquals("images/illustrations/DOM01.webp", captor.getValue().key());
    }

    @Test
    void deleteIgnoresBlankOrExternalUrls() {
        service.delete(null);
        service.delete("  ");
        service.delete("https://external.test/images/illustrations/DOM01.webp");

        verify(s3Client, never()).deleteObject(any(DeleteObjectRequest.class));
    }

    private MultipartFile validImage(int size) throws Exception {
        MultipartFile image = org.mockito.Mockito.mock(MultipartFile.class);
        when(image.isEmpty()).thenReturn(false);
        when(image.getSize()).thenReturn((long) size);
        when(image.getContentType()).thenReturn("IMAGE/WebP");
        when(image.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[size]));
        return image;
    }
}
