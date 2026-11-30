package com.mundomanitas.api.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.flyway.autoconfigure.FlywayDataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Conecta la app a Neon usando {@code DATABASE_URL}.
 *
 * <p>Neon entrega una URL {@code postgresql://usuario:clave@host/base}, mientras
 * que el driver JDBC espera {@code jdbc:postgresql://...}. Esta configuración
 * hace la conversión y mantiene HikariCP, el pool que ya usa Spring Boot.</p>
 *
 * <p>Las migraciones de Flyway usan {@code DATABASE_URL_UNPOOLED} cuando está
 * disponible: el pool de Neon (PgBouncer en modo transacción) no conserva el
 * estado de sesión que necesitan algunas migraciones.</p>
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "app.neon", name = "enabled", havingValue = "true")
public class NeonDatabaseConfig {

    @Bean
    @Primary
    DataSource dataSource(
            @Value("${app.neon.database-url:}") String databaseUrl,
            @Value("${spring.datasource.username:mundo_manitas}") String defaultUser,
            @Value("${spring.datasource.password:mundo_manitas}") String defaultPassword
    ) {
        return buildDataSource(databaseUrl, defaultUser, defaultPassword, "neon-pool");
    }

    @Bean
    @FlywayDataSource
    DataSource flywayDataSource(
            @Value("${app.neon.unpooled-database-url:}") String unpooledUrl,
            @Value("${app.neon.database-url:}") String databaseUrl,
            @Value("${spring.datasource.username:mundo_manitas}") String defaultUser,
            @Value("${spring.datasource.password:mundo_manitas}") String defaultPassword
    ) {
        String directUrl = unpooledUrl == null || unpooledUrl.isBlank() ? databaseUrl : unpooledUrl;
        return buildDataSource(directUrl, defaultUser, defaultPassword, "neon-flyway");
    }

    private static DataSource buildDataSource(
            String url, String defaultUser, String defaultPassword, String poolName) {
        ParsedDatabase parsed = parse(url);
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(parsed.jdbcUrl());
        config.setUsername(parsed.username() == null ? defaultUser : parsed.username());
        config.setPassword(parsed.password() == null ? defaultPassword : parsed.password());
        config.setDriverClassName("org.postgresql.Driver");
        config.setPoolName(poolName);
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(1);
        config.setConnectionTimeout(30_000);
        return new HikariDataSource(config);
    }

    /** Convierte una URL de Neon en una URL JDBC y credenciales separadas. */
    static ParsedDatabase parse(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new IllegalStateException(
                    "Falta DATABASE_URL: ejecuta `neon deploy` o define la variable");
        }
        if (rawUrl.startsWith("jdbc:postgresql://")) {
            return parseJdbc(rawUrl);
        }

        URI uri;
        try {
            uri = URI.create(rawUrl);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("DATABASE_URL no es una URL válida", exception);
        }
        String scheme = uri.getScheme();
        if (!"postgresql".equals(scheme) && !"postgres".equals(scheme)) {
            throw new IllegalStateException(
                    "DATABASE_URL debe empezar con postgresql:// o postgres://");
        }
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new IllegalStateException("DATABASE_URL no incluye un host");
        }
        String database = uri.getPath() == null ? "" : uri.getPath().replaceFirst("^/", "");
        if (database.isBlank()) {
            throw new IllegalStateException("DATABASE_URL no incluye el nombre de la base");
        }

        int port = uri.getPort() == -1 ? 5432 : uri.getPort();
        StringBuilder jdbc = new StringBuilder("jdbc:postgresql://")
                .append(host)
                .append(':')
                .append(port)
                .append('/')
                .append(database);
        if (uri.getRawQuery() != null && !uri.getRawQuery().isBlank()) {
            jdbc.append('?').append(uri.getRawQuery());
        }

        String username = null;
        String password = null;
        String userInfo = uri.getRawUserInfo();
        if (userInfo != null && !userInfo.isBlank()) {
            int colon = userInfo.indexOf(':');
            if (colon < 0) {
                username = decode(userInfo);
            } else {
                username = decode(userInfo.substring(0, colon));
                password = decode(userInfo.substring(colon + 1));
            }
        }
        return new ParsedDatabase(jdbc.toString(), username, password);
    }

    /**
     * Algunos Dockerfiles convierten DATABASE_URL a JDBC antes de arrancar y
     * dejan usuario/contraseña dentro de la autoridad (lo que el driver JDBC
     * rechaza). Los extraemos y construimos una URL JDBC válida.
     */
    static ParsedDatabase parseJdbc(String jdbcUrl) {
        String prefix = "jdbc:postgresql://";
        String rest = jdbcUrl.substring(prefix.length());
        int slash = rest.indexOf('/');
        if (slash < 0) {
            throw new IllegalStateException("DATABASE_URL JDBC no incluye el nombre de la base");
        }
        String authority = rest.substring(0, slash);
        String tail = rest.substring(slash + 1);

        String username = null;
        String password = null;
        int at = authority.lastIndexOf('@');
        if (at >= 0) {
            String userInfo = authority.substring(0, at);
            authority = authority.substring(at + 1);
            int colon = userInfo.indexOf(':');
            if (colon < 0) {
                username = decode(userInfo);
            } else {
                username = decode(userInfo.substring(0, colon));
                password = decode(userInfo.substring(colon + 1));
            }
        }

        return new ParsedDatabase(prefix + authority + '/' + tail, username, password);
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    record ParsedDatabase(String jdbcUrl, String username, String password) {
    }
}
