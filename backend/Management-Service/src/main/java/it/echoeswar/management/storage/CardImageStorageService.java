package it.echoeswar.management.storage;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Service
@RequiredArgsConstructor
public class CardImageStorageService {

    private static final Set<String> ALLOWED_CONTENT_TYPES =
            Set.of("image/webp");
    private final S3Client s3Client;
    private final S3StorageProperties properties;

    public String upload(String cardCode, MultipartFile image) {
        validate(image);

        String contentType = image.getContentType().toLowerCase(Locale.ROOT);
        String objectKey = "images/illustrations/" + normalize(cardCode) + extension(contentType);

        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(properties.bucket())
                    .key(objectKey)
                    .contentType(contentType)
                    .contentLength(image.getSize())
                    .build();

            s3Client.putObject(
                    request,
                    RequestBody.fromInputStream(image.getInputStream(), image.getSize())
            );

            return properties.publicBaseUrl() + "/" + objectKey;
        } catch (IOException | S3Exception exception) {
            throw new IllegalStateException("The card image could not be uploaded.", exception);
        }
    }

    public void delete(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return;
        }

        String prefix = properties.publicBaseUrl() + "/";
        if (!imageUrl.startsWith(prefix)) {
            return;
        }

        String key = imageUrl.substring(prefix.length());
        s3Client.deleteObject(DeleteObjectRequest.builder()
                .bucket(properties.bucket())
                .key(key)
                .build());
    }

    private void validate(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new IllegalArgumentException("The card image is required.");
        }

        if (image.getSize() > properties.maxFileSize()) {
            throw new IllegalArgumentException("The card image is too large.");
        }

        if (image.getContentType() == null
                || !ALLOWED_CONTENT_TYPES.contains(image.getContentType().toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Only WebP images are supported.");
        }
    }

    private String normalize(String cardCode) {
        return cardCode.trim()
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9_-]", "-");
    }

    private String extension(String contentType) {
        if (!"image/webp".equals(contentType)) {
            throw new IllegalArgumentException(
                    "Only WebP images are supported."
            );
        }

        return ".webp";
    }
}
