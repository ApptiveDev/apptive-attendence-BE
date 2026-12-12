package apptive.attendence.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URL;
import java.time.Duration;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class R2Service {

    private final S3Presigner r2Presigner;

    @Value("${R2_BUCKET_NAME}")
    private String bucketName;

    private final Integer presignedUrlDuration = 3600;

    public String createObjectKey(Long attendenceId, String fileName) {
        String extension = "";
        if (fileName != null && fileName.lastIndexOf('.') != -1) {
            extension = fileName.substring(fileName.lastIndexOf('.')).toLowerCase();
        }
        return "document/" + attendenceId + "/" + UUID.randomUUID() + extension;
    }

    public URL generatePutPresignedURL(String key, String contentType) {
        PutObjectRequest objectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(contentType)
                .build();

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofSeconds(presignedUrlDuration))
                .putObjectRequest(objectRequest)
                .build();

        return r2Presigner.presignPutObject(presignRequest).url();
    }

    public URL generateGetPresignedURL(String key) {
        GetObjectRequest objectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();

        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofSeconds(presignedUrlDuration))
                .getObjectRequest(objectRequest)
                .build();

        return r2Presigner.presignGetObject(presignRequest).url();
    }
}
