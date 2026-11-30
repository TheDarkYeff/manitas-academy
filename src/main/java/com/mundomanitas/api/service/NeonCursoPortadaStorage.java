package com.mundomanitas.api.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

/** Portadas de curso en Neon Object Storage. */
@Service
@ConditionalOnExpression(com.mundomanitas.api.config.StorageConditions.S3_ACTIVO)
public class NeonCursoPortadaStorage implements CursoPortadaStorage {

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private static final String URL_PREFIX = "/uploads/covers/";
    private static final String KEY_PREFIX = "covers/";

    private final S3Objects objects;
    private final long maxBytes;

    public NeonCursoPortadaStorage(
            S3Objects objects,
            @Value("${app.upload.max-cover-bytes:2097152}") long maxBytes
    ) {
        this.objects = objects;
        this.maxBytes = maxBytes;
    }

    @Override
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elige una portada");
        }
        String extension = EXTENSIONS.get(file.getContentType());
        if (extension == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La portada debe ser JPG, PNG o WebP");
        }
        if (file.getSize() > maxBytes) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La portada no puede superar los 2 MB");
        }
        String name = UUID.randomUUID() + "." + extension;
        objects.put(KEY_PREFIX + name, file, file.getContentType());
        return URL_PREFIX + name;
    }

    @Override
    public void delete(String url) {
        if (url == null || !url.startsWith(URL_PREFIX)) return;
        String name = url.substring(URL_PREFIX.length());
        if (!name.matches("[0-9a-f-]+\\.(jpg|png|webp)")) return;
        objects.delete(KEY_PREFIX + name);
    }

    @Override
    public Path directory() {
        return Path.of(System.getProperty("java.io.tmpdir"), "neon-covers");
    }
}
