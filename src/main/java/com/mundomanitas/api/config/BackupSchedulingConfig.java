package com.mundomanitas.api.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activa el motor de tareas programadas solo cuando el backup automático está encendido. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "app.backup", name = "enabled", havingValue = "true")
public class BackupSchedulingConfig {
}
