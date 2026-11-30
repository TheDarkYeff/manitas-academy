-- PRINCIPAL_NAME guarda el email de la cuenta, que admite hasta 254
-- caracteres; con 100 la sesión no se podía guardar y el login fallaba.
ALTER TABLE SPRING_SESSION ALTER COLUMN PRINCIPAL_NAME TYPE VARCHAR(254);
