package com.mundomanitas.api.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StorageStartupLoggerTest {

    @Test
    void driverLocalExplicaComoActivarS3() {
        StorageStartupLogger logger = new StorageStartupLogger("S3", "media", "r", "e", "k", "s");

        assertThat(logger.describe()).isEqualTo(
                "storage: local (APP_STORAGE_DRIVER='S3'; usa exactamente 's3' para Neon Object Storage)");
    }

    @Test
    void s3SinCredencialesNombraLasQueFaltanSinValores() {
        StorageStartupLogger logger = new StorageStartupLogger("s3", "media", "us-east-1", "", "clave", " ");

        assertThat(logger.describe())
                .startsWith("storage: local (")
                .contains("NEON_STORAGE_ENDPOINT, NEON_STORAGE_SECRET_ACCESS_KEY")
                .doesNotContain("clave");
    }

    @Test
    void s3CompletoMuestraBucketYEndpoint() {
        StorageStartupLogger logger = new StorageStartupLogger(
                "s3", "media", "us-east-1", "https://s3.example", "clave", "secreto");

        assertThat(logger.describe())
                .isEqualTo("storage: s3 (bucket=media, endpoint=https://s3.example)")
                .doesNotContain("clave", "secreto");
    }
}
