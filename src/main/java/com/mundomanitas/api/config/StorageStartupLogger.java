package com.mundomanitas.api.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Informa al arrancar qué almacenamiento quedó activo. Si se pidió S3 pero
 * falta alguna variable, la app usa disco local en silencio; este log nombra
 * las variables que faltan (nunca sus valores).
 */
@Component
public class StorageStartupLogger implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StorageStartupLogger.class);

    private final String driver;
    private final String bucket;
    private final Map<String, String> credenciales = new LinkedHashMap<>();

    public StorageStartupLogger(@Value("${app.storage.driver:local}") String driver,
                                @Value("${app.storage.bucket:uploads}") String bucket,
                                @Value("${app.storage.region:}") String region,
                                @Value("${app.storage.endpoint:}") String endpoint,
                                @Value("${app.storage.access-key-id:}") String accessKeyId,
                                @Value("${app.storage.secret-access-key:}") String secretAccessKey) {
        this.driver = driver;
        this.bucket = bucket;
        credenciales.put("NEON_STORAGE_REGION", region);
        credenciales.put("NEON_STORAGE_ENDPOINT", endpoint);
        credenciales.put("NEON_STORAGE_ACCESS_KEY_ID", accessKeyId);
        credenciales.put("NEON_STORAGE_SECRET_ACCESS_KEY", secretAccessKey);
    }

    @Override
    public void run(ApplicationArguments args) {
        String mensaje = describe();
        if (mensaje.startsWith("storage: local (")) {
            log.warn(mensaje);
        } else {
            log.info(mensaje);
        }
    }

    String describe() {
        if (!"s3".equals(driver)) {
            return "storage: local (APP_STORAGE_DRIVER='" + driver
                    + "'; usa exactamente 's3' para Neon Object Storage)";
        }
        List<String> faltan = new ArrayList<>();
        credenciales.forEach((nombre, valor) -> {
            if (valor == null || valor.isBlank()) faltan.add(nombre);
        });
        if (!faltan.isEmpty()) {
            return "storage: local (APP_STORAGE_DRIVER=s3 pero faltan "
                    + String.join(", ", faltan) + "; los archivos no llegan a Neon)";
        }
        return "storage: s3 (bucket=" + bucket + ", endpoint=" + credenciales.get("NEON_STORAGE_ENDPOINT") + ")";
    }
}
