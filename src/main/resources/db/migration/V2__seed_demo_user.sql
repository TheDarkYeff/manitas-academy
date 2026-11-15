-- =====================================================================
-- V2: cuenta de demostración para probar el inicio de sesión
--
-- No modifica V1 (Flyway guarda su checksum). El hash corresponde a la
-- contraseña "manitas123" y se generó con BCryptPasswordEncoder.
--
-- Solo para desarrollo y pruebas locales. Antes de desplegar, borrar esta
-- cuenta o quitar este script del historial de migraciones.
-- =====================================================================

insert into users (email, password_hash, full_name, role)
values (
    'demo@mundomanitas.pe',
    '$2a$10$KtHJ7pH.6AhLPkTf1R8pBeKifoGdvlgMDpIHLGJF3VF5M8Sb8q47y',
    'Cuenta de demostración',
    'STUDENT'
)
on conflict (lower(email)) do nothing;
