package com.mundomanitas.api.config;

/**
 * Condiciones compartidas para elegir el almacenamiento de archivos.
 *
 * <p>S3 solo se activa cuando el driver es {@code s3} y están presentes las
 * credenciales y el endpoint. Si falta alguno, se usa almacenamiento local y
 * la aplicación arranca igual.</p>
 */
public final class StorageConditions {

    private static final String CREDENCIALES =
            "'${app.storage.region:}' != '' and " +
            "'${app.storage.endpoint:}' != '' and " +
            "'${app.storage.access-key-id:}' != '' and " +
            "'${app.storage.secret-access-key:}' != ''";

    public static final String S3_ACTIVO =
            "'${app.storage.driver:local}' == 's3' and " + CREDENCIALES;

    public static final String LOCAL_ACTIVO =
            "'${app.storage.driver:local}' != 's3' or not (" + CREDENCIALES + ")";

    private StorageConditions() {
    }
}
