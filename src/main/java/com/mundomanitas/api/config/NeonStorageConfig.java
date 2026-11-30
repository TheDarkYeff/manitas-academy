package com.mundomanitas.api.config;

import com.mundomanitas.api.service.S3Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

import java.net.URI;

/**
 * Cliente S3 para Neon Object Storage.
 *
 * <p>Neon habla S3 con direccionamiento path-style y firma SigV4. Las
 * credenciales y el endpoint llegan como NEON_STORAGE_* (en Vercel, donde
 * AWS_* está reservado) o como variables AWS_* inyectadas por
 * {@code neon deploy}; el bucket se declara en {@code neon.ts}.</p>
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnExpression(com.mundomanitas.api.config.StorageConditions.S3_ACTIVO)
public class NeonStorageConfig {

    @Bean
    S3Client s3Client(
            @Value("${app.storage.region:}") String region,
            @Value("${app.storage.endpoint:}") String endpoint,
            @Value("${app.storage.access-key-id:}") String accessKeyId,
            @Value("${app.storage.secret-access-key:}") String secretAccessKey
    ) {
        require(region, "NEON_STORAGE_REGION");
        require(endpoint, "NEON_STORAGE_ENDPOINT");
        require(accessKeyId, "NEON_STORAGE_ACCESS_KEY_ID");
        require(secretAccessKey, "NEON_STORAGE_SECRET_ACCESS_KEY");

        return S3Client.builder()
                .region(Region.of(region))
                .endpointOverride(URI.create(endpoint))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKeyId, secretAccessKey)))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .build())
                .build();
    }

    @Bean
    S3Objects s3Objects(S3Client s3, @Value("${app.storage.bucket:uploads}") String bucket) {
        require(bucket, "NEON_BUCKET");
        return new S3Objects(s3, bucket);
    }

    private static void require(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Falta " + name + ": ejecuta `neon deploy` o define la variable");
        }
    }
}
