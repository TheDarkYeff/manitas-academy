-- =====================================================================
-- V22: retira los identificadores de Stripe.
--
-- El historial de pagos se conserva (plan, monto, moneda, estado y fin del
-- período). Solo desaparecen las columnas que apuntaban a la pasarela
-- anterior. Las migraciones V1..V21 quedan intactas: Flyway valida su
-- checksum y no deben reescribirse.
-- =====================================================================

alter table users
    drop column if exists stripe_customer_id;

alter table payments
    drop column if exists stripe_session_id,
    drop column if exists stripe_payment_intent_id,
    drop column if exists stripe_subscription_id;

comment on column users.subscription_end is
    'Fin del período pagado, informado por la pasarela de pago.';
