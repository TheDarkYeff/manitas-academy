package com.mundomanitas.api.controller;

import com.mundomanitas.api.service.S3Objects;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;

/**
 * Sirve avatares y portadas del bucket privado de Neon.
 *
 * <p>Las plantillas siguen usando {@code /uploads/...}; este controlador lee el
 * objeto con las credenciales del servidor, así el navegador nunca recibe una
 * URL firmada ni credenciales de S3.</p>
 */
@RestController
@ConditionalOnProperty(prefix = "app.storage", name = "driver", havingValue = "s3")
public class NeonStorageController {

    private static final String IMAGE_NAME =
            "[0-9a-f-]+\\.(jpg|png|webp)";

    private final S3Objects objects;

    public NeonStorageController(S3Objects objects) {
        this.objects = objects;
    }

    @GetMapping("/uploads/avatars/{name}")
    ResponseEntity<byte[]> avatar(@PathVariable String name) {
        return serve("avatars/", name);
    }

    @GetMapping("/uploads/covers/{name}")
    ResponseEntity<byte[]> cover(@PathVariable String name) {
        return serve("covers/", name);
    }

    private ResponseEntity<byte[]> serve(String prefix, String name) {
        if (!name.matches(IMAGE_NAME)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La imagen no existe");
        }
        String key = prefix + name;
        byte[] bytes = objects.get(key);
        String contentType = objects.contentType(key);
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(contentType);
        } catch (RuntimeException exception) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(mediaType)
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .body(bytes);
    }
}
