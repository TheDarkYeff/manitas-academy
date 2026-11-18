-- =====================================================================
-- V3: recuperación de contraseña
--
-- Guarda el hash del token que viaja en el enlace del correo, nunca el
-- token en claro: si alguien lee la tabla no puede usarlo.
--
-- Un token vence a los 30 minutos y se marca con used_at al cambiarse la
-- contraseña, así no se puede reutilizar el mismo enlace.
-- =====================================================================

create table password_reset_tokens (
    id         uuid        primary key default gen_random_uuid(),
    user_id    uuid        not null references users (id) on delete cascade,
    token_hash text        not null,
    expires_at timestamptz not null,
    used_at    timestamptz,
    created_at timestamptz not null default now()
);

create unique index ux_password_reset_tokens_hash on password_reset_tokens (token_hash);
create index ix_password_reset_tokens_user on password_reset_tokens (user_id);
