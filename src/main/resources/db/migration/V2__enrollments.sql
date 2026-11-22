-- =====================================================================
-- V2: inscripciones a cursos
--
-- Una fila por persona y curso. El catálogo todavía vive en Java
-- (CourseCatalog), así que se guarda el slug y no una clave foránea;
-- cuando el catálogo pase a PostgreSQL, el slug se convierte en id.
--
-- Convenciones de V1: uuid, timestamptz y text.
-- =====================================================================

create table enrollments (
    id          uuid        primary key default gen_random_uuid(),
    user_id     uuid        not null references users (id) on delete cascade,
    course_slug text        not null,
    enrolled_at timestamptz not null default now()
);

-- Inscribirse dos veces al mismo curso no crea filas repetidas.
create unique index ux_enrollments_user_course
    on enrollments (user_id, course_slug);

create index ix_enrollments_user
    on enrollments (user_id);
