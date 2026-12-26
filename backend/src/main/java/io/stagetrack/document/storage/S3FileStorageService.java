package io.stagetrack.document.storage;

import java.net.URI;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.*;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Service
@ConditionalOnProperty(name="documents.storage",havingValue="s3")
public class S3FileStorageService implements FileStorageService, AutoCloseable {
    private final S3Client client;
    private final String bucket;

    public S3FileStorageService(@Value("${documents.endpoint}") URI endpoint,
            @Value("${documents.bucket}") String bucket, @Value("${documents.region:us-east-1}") String region,
            @Value("${documents.access}") String access, @Value("${documents.secret}") String secret) {
        this.bucket = bucket;
        client = S3Client.builder().endpointOverride(endpoint).region(Region.of(region)).forcePathStyle(true)
            .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(access,secret))).build();
    }

    public void put(UUID key, byte[] bytes) {
        client.putObject(r -> r.bucket(bucket).key(key.toString()).ifNoneMatch("*"), RequestBody.fromBytes(bytes));
    }

    public byte[] read(UUID key) {
        return client.getObjectAsBytes(r -> r.bucket(bucket).key(key.toString())).asByteArray();
    }

    public boolean exists(UUID key) {
        try {
            client.headObject(r -> r.bucket(bucket).key(key.toString()));
            return true;
        } catch (S3Exception e) {
            if (e.statusCode() == 404) return false;
            throw e;
        }
    }

    public void delete(UUID key) { client.deleteObject(r -> r.bucket(bucket).key(key.toString())); }
    public void close() { client.close(); }
}
