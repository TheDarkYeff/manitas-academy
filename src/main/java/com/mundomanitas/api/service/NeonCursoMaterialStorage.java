package com.mundomanitas.api.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Documentos de curso en Neon Object Storage.
 *
 * <p>El bucket es privado: la aplicación sigue sirviendo las descargas desde
 * su propio panel, y solo guarda en PostgreSQL la URL interna.</p>
 */
@Service
@ConditionalOnExpression(com.mundomanitas.api.config.StorageConditions.S3_ACTIVO)
public class NeonCursoMaterialStorage implements CursoMaterialStorage {

    private static final Map<String, String> BY_CONTENT_TYPE = Map.of(
            "application/pdf", "pdf",
            "application/msword", "doc",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "docx",
            "application/vnd.ms-powerpoint", "ppt",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation", "pptx",
            "text/plain", "txt"
    );

    private static final Map<String, String> BY_EXTENSION = Map.of(
            "pdf", "application/pdf",
            "doc", "application/msword",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "ppt", "application/vnd.ms-powerpoint",
            "pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "txt", "text/plain"
    );

    private static final String KEY_PREFIX = "materials/";

    private final S3Objects objects;
    private final long maxBytes;

    public NeonCursoMaterialStorage(
            S3Objects objects,
            @Value("${app.upload.max-material-bytes:10485760}") long maxBytes
    ) {
        this.objects = objects;
        this.maxBytes = maxBytes;
    }

    @Override
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elige un documento");
        }
        String extension = extensionOf(file);
        if (extension == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El documento debe ser PDF, DOC, DOCX, PPT, PPTX o TXT");
        }
        if (file.getSize() > maxBytes) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El documento no puede superar el tamaño permitido");
        }
        String name = UUID.randomUUID() + "." + extension;
        String contentType = BY_EXTENSION.getOrDefault(extension, "application/octet-stream");
        objects.put(KEY_PREFIX + name, file, contentType);
        return URL_PREFIX + name;
    }

    @Override
    public byte[] read(String url) {
        return objects.get(KEY_PREFIX + fileNombreOf(url));
    }

    @Override
    public String contenidoTipo(String url) {
        String key = KEY_PREFIX + fileNombreOf(url);
        try {
            String stored = objects.contentType(key);
            if (stored != null && !stored.isBlank()) {
                return stored;
            }
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode().value() != 404) {
                throw exception;
            }
        }
        String name = fileNombreOf(url);
        String extension = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        return BY_EXTENSION.getOrDefault(extension, "application/octet-stream");
    }

    @Override
    public void delete(String url) {
        if (url == null || !url.startsWith(URL_PREFIX)) return;
        objects.delete(KEY_PREFIX + fileNombreOf(url));
    }

    @Override
    public Path directory() {
        return Path.of(System.getProperty("java.io.tmpdir"), "neon-materials");
    }

    private String fileNombreOf(String url) {
        if (url == null || !url.startsWith(URL_PREFIX)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El documento no existe");
        }
        String name = url.substring(URL_PREFIX.length());
        if (!name.matches("[0-9a-f-]{36}\\.(pdf|doc|docx|ppt|pptx|txt)")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El documento no existe");
        }
        return name;
    }

    private String extensionOf(MultipartFile file) {
        String fromTipo = BY_CONTENT_TYPE.get(file.getContentType());
        if (fromTipo != null) return fromTipo;
        String original = file.getOriginalFilename();
        if (original == null || original.isBlank()) return null;
        String base = Path.of(original.replace('\\', '/')).getFileName().toString();
        int dot = base.lastIndexOf('.');
        if (dot < 0) return null;
        String extension = base.substring(dot + 1).toLowerCase(Locale.ROOT);
        return BY_EXTENSION.containsKey(extension) ? extension : null;
    }
}
