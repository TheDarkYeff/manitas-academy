-- =====================================================================
-- V20: audiencia de videos según discapacidad declarada al registrarse.
--
-- Se guarda solo un indicador: si la persona tiene discapacidad. No se
-- guarda ningún diagnóstico, documento ni detalle médico. Las cuentas
-- existentes que usaban LSP se migran para no perder su audiencia.
-- =====================================================================

alter table users
    add column tiene_discapacidad boolean not null default false;

update users
    set tiene_discapacidad = uses_lsp
    where uses_lsp;

comment on column users.tiene_discapacidad is
    'Indica si la persona tiene discapacidad, para elegir la audiencia de los videos; sin detalle médico.';
