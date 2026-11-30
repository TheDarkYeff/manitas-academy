package com.mundomanitas.api.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.io.InputStream;

/**
 * Operaciones mínimas sobre el bucket de Neon Object Storage.
 *
 * <p>Las claves son relativas al bucket ({@code avatars/...},
 * {@code covers/...}, {@code materials/...}); en PostgreSQL se guarda la URL
 * interna, no las credenciales.</p>
 */
public class S3Objects {

    private final S3Client s3;
    private final String bucket;

    public S3Objects(S3Client s3, String bucket) {
        this.s3 = s3;
        this.bucket = bucket;
    }

    public void put(String key, MultipartFile file, String contentType) {
        try (InputStream input = file.getInputStream()) {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType(contentType)
                    .build();
            s3.putObject(request, RequestBody.fromInputStream(input, file.getSize()));
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer el archivo", exception);
        } catch (S3Exception exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "No se pudo guardar el archivo en Neon", exception);
        }
    }

    public byte[] get(String key) {
        try (ResponseInputStream<GetObjectResponse> input = s3.getObject(
                GetObjectRequest.builder().bucket(bucket).key(key).build())) {
            return input.readAllBytes();
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer el archivo", exception);
        } catch (S3Exception exception) {
            throw translate(exception, "El archivo no existe");
        }
    }

    public String contentType(String key) {
        try {
            HeadObjectResponse response = s3.headObject(
                    HeadObjectRequest.builder().bucket(bucket).key(key).build());
            return response.contentType();
        } catch (S3Exception exception) {
            throw translate(exception, "El archivo no existe");
        }
    }

    public void delete(String key) {
        try {
            s3.deleteObject(builder -> builder.bucket(bucket).key(key));
        } catch (S3Exception exception) {
            // La base ya no apunta al archivo: el borrado es best-effort.
            if (exception.statusCode() != 404) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY, "No se pudo borrar el archivo en Neon", exception);
            }
        }
    }

    private ResponseStatusException translate(S3Exception exception, String notFoundMessage) {
        if (exception.statusCode() == 404) {
            return new ResponseStatusException(HttpStatus.NOT_FOUND, notFoundMessage, exception);
        }
        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY, "Neon Object Storage no respondió", exception);
    }
}
