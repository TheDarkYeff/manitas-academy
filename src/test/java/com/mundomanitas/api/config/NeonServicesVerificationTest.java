package com.mundomanitas.api.config;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.net.URI;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Verificación manual contra los servicios reales de Neon.
 *
 * <p>Se salta sola en la suite normal. Para ejecutarla:</p>
 * <pre>
 * . .\scripts\load-env.ps1
 * $env:NEON_VERIFY = "true"
 * .\mvnw.cmd -Dtest=NeonServicesVerificationTest test
 * </pre>
 */
class NeonServicesVerificationTest {

    @Test
    void postgresAcceptsWriteAndRead() throws Exception {
        assumeTrue(enabled(), "Define NEON_VERIFY=true y carga .env");
        String url = System.getenv("DATABASE_URL");
        assumeTrue(url != null && !url.isBlank(), "Falta DATABASE_URL");

        NeonDatabaseConfig.ParsedDatabase parsed = NeonDatabaseConfig.parse(url);
        String user = parsed.username() == null ? System.getenv("DB_USER") : parsed.username();
        String password = parsed.password() == null ? System.getenv("DB_PASSWORD") : parsed.password();

        try (Connection connection = DriverManager.getConnection(parsed.jdbcUrl(), user, password);
             Statement statement = connection.createStatement()) {
            statement.execute("create temp table neon_verify (id integer primary key, value text)");
            statement.execute("insert into neon_verify values (1, 'ok')");
            try (ResultSet result = statement.executeQuery(
                    "select value from neon_verify where id = 1")) {
                assertThat(result.next()).isTrue();
                assertThat(result.getString(1)).isEqualTo("ok");
            }
            statement.execute("drop table neon_verify");
        }
    }

    @Test
    void objectStorageAcceptsPutGetDelete() {
        assumeTrue(enabled(), "Define NEON_VERIFY=true y carga .env");
        String endpoint = System.getenv("AWS_ENDPOINT_URL_S3");
        String region = System.getenv("AWS_REGION");
        String accessKey = System.getenv("AWS_ACCESS_KEY_ID");
        String secretKey = System.getenv("AWS_SECRET_ACCESS_KEY");
        String bucket = System.getenv("NEON_BUCKET");
        assumeTrue(endpoint != null && region != null && accessKey != null
                && secretKey != null && bucket != null,
                "Faltan variables AWS_* o NEON_BUCKET");

        String key = "verification/" + UUID.randomUUID() + ".txt";
        try (S3Client s3 = S3Client.builder()
                .region(Region.of(region))
                .endpointOverride(URI.create(endpoint))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKey, secretKey)))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .build())
                .build()) {
            s3.putObject(PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType("text/plain")
                    .build(), RequestBody.fromString("ok"));

            String content = s3.getObjectAsBytes(GetObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .build())
                    .asUtf8String();
            assertThat(content).isEqualTo("ok");

            s3.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build());
        }
    }

    private static boolean enabled() {
        return "true".equalsIgnoreCase(System.getenv("NEON_VERIFY"));
    }
}
