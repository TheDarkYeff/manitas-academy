package com.mundomanitas.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.mundomanitas.api.config.MercadoPagoConfig;
import com.mundomanitas.api.model.*;
import com.mundomanitas.api.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import java.time.OffsetDateTime;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class MercadoPagoServiceTest {
    final PagoRepository payments = mock(PagoRepository.class);
    final UsuarioRepository users = mock(UsuarioRepository.class);
    final MercadoPagoClient client = mock(MercadoPagoClient.class);
    final MercadoPagoConfig config = new MercadoPagoConfig("public", "secret", "webhook", "2920035809", "376933370671413");
    final MercadoPagoService service = new MercadoPagoService(payments, users, client, config);
    final Usuario user = new Usuario("student@example.com", "hash", "Student");
    final Pago pago = new Pago(user, Plan.MONTHLY);

    MercadoPagoServiceTest() {
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(pago, "id", UUID.randomUUID());
        when(users.lockById(user.getId())).thenReturn(Optional.of(user));
        when(payments.lockById(pago.getId())).thenReturn(Optional.of(pago));
    }

    ObjectNode response(String status) {
        return new ObjectMapper().createObjectNode().put("id", "12345").put("status", status)
                .put("external_reference", pago.getId().toString()).put("collector_id", "2920035809")
                .put("currency_id", "PEN").put("transaction_amount", 29);
    }

    @Test void approvedActivatesOnceAndExtendsExistingPeriod() {
        OffsetDateTime previous = OffsetDateTime.now().plusDays(10);
        user.activateSubscription(Plan.MONTHLY, previous);
        assertThat(service.apply(pago, response("approved"))).isEqualTo("PAID");
        assertThat(user.getSubscriptionFin()).isEqualTo(previous.plusMonths(1));
        service.apply(pago, response("approved"));
        assertThat(user.getSubscriptionFin()).isEqualTo(previous.plusMonths(1));
    }

    @Test void pendingAndRejectedNeverActivate() {
        assertThat(service.apply(pago, response("in_process"))).isEqualTo("PENDING");
        assertThat(service.apply(pago, response("rejected"))).isEqualTo("FAILED");
        assertThat(user.isPremium()).isFalse();
    }

    @Test void refusesWrongAmountCurrencyCollectorAndReference() {
        for (String field : List.of("transaction_amount", "currency_id", "collector_id", "external_reference")) {
            ObjectNode data = response("approved");
            if (field.equals("transaction_amount")) data.put(field, 1); else data.put(field, "wrong");
            assertThatThrownBy(() -> service.apply(pago, data)).isInstanceOf(ResponseStatusException.class);
        }
        assertThat(user.isPremium()).isFalse();
        assertThat(pago.isPending()).isTrue();
    }

    @Test void serverSetsAmountAndIdempotencyKey() {
        when(client.create(anyString(), anyMap())).thenReturn(response("approved"));
        service.charge(user.getId(), pago.getId(), Map.of("token", "token", "payment_method_id", "visa", "transaction_amount", 1));
        verify(client).create(eq(pago.getId().toString()), argThat(body ->
                body.get("transaction_amount").toString().equals("29.00") && body.get("installments").equals(1)));
    }

    @Test void rejectsOtherUsersBeforeCallingProvider() {
        assertThatThrownBy(() -> service.charge(UUID.randomUUID(), pago.getId(), Map.of())).isInstanceOf(ResponseStatusException.class);
        verifyNoInteractions(client);
    }

    @Test void refundsCannotBeReactivatedByOldApprovedNotification() {
        service.apply(pago, response("approved"));
        service.apply(pago, response("refunded"));
        service.apply(pago, response("approved"));
        assertThat(pago.getStatus()).isEqualTo("REFUNDED");
        assertThat(user.isPremium()).isFalse();
    }

    @Test void expiredMembershipDoesNotAllowPremiumAccess() {
        user.activateSubscription(Plan.MONTHLY, OffsetDateTime.now().minusDays(1));
        assertThat(user.isPremium()).isFalse();
    }

    @Test void missingCredentialsDisableCheckout() {
        var empty = new MercadoPagoConfig("", "", "", "2920035809", "376933370671413");
        assertThat(empty.checkoutEnabled()).isFalse();
        assertThat(empty.enabled()).isFalse();
        assertThatThrownBy(() -> new MercadoPagoService(payments, users, client, empty).start(user.getId(), Plan.MONTHLY))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> service.start(user.getId(), Plan.FREE)).isInstanceOf(ResponseStatusException.class);
    }

    @Test void checkoutWorksWithoutWebhookSecret() {
        var sinWebhook = new MercadoPagoConfig("public", "secret", "", "2920035809", "376933370671413");
        assertThat(sinWebhook.checkoutEnabled()).isTrue();
        assertThat(sinWebhook.enabled()).isFalse();

        when(users.findById(user.getId())).thenReturn(Optional.of(user));
        when(payments.saveAndFlush(any(Pago.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var sinWebhookService = new MercadoPagoService(payments, users, client, sinWebhook);
        assertThatCode(() -> sinWebhookService.start(user.getId(), Plan.MONTHLY))
                .doesNotThrowAnyException();
    }
}
