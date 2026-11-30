(() => {
    'use strict';
    const section = document.getElementById('mp-checkout');
    if (!section) return;
    const message = document.getElementById('mp-message');
    const buttons = [...document.querySelectorAll('[data-checkout-plan]')];
    let brick;
    async function post(url, body, json = false) {
        const response = await fetch(url, {
            method: 'POST', credentials: 'same-origin',
            headers: { [section.dataset.csrfHeader]: section.dataset.csrf,
                'Content-Type': json ? 'application/json' : 'application/x-www-form-urlencoded' },
            body: json ? JSON.stringify(body) : body.toString()
        });
        if (!response.ok || response.redirected) throw new Error('No se pudo confirmar la operación. Reintenta o revisa tu historial.');
        return response.json();
    }
    buttons.forEach(button => button.addEventListener('click', async () => {
        buttons.forEach(b => b.disabled = true);
        section.hidden = false;
        document.getElementById('mp-title').focus();
        message.textContent = 'Preparando el pago…';
        try {
            if (!window.MercadoPago) throw new Error('No se pudo cargar Mercado Pago. Recarga la página.');
            if (brick) await brick.unmount();
            const order = await post('/panel/facturacion/checkout', new URLSearchParams({plan: button.dataset.checkoutPlan}));
            // Keep this order and its request for retries after an uncertain network outcome.
            let submitted;
            brick = await new MercadoPago(order.publicKey, {locale: 'es-PE'}).bricks().create('cardPayment', 'mp-card', {
                initialization: {amount: order.amount},
                customization: {paymentMethods: {maxInstallments: 1}},
                callbacks: {
                    onReady: () => { message.textContent = 'Completa los datos de tu tarjeta.'; },
                    onError: () => { message.textContent = 'Revisa los datos o recarga la página si el formulario no aparece.'; },
                    onSubmit: async form => {
                        submitted = submitted || form;
                        message.textContent = 'Confirmando el pago…';
                        try {
                            const result = await post('/panel/facturacion/checkout/' + order.id, submitted, true);
                            if (result.status === 'PAID') { window.location.assign('/panel/facturacion'); return; }
                            message.textContent = result.status === 'PENDING'
                                ? 'Tu pago está pendiente. La membresía se activará cuando Mercado Pago lo confirme. Consulta tu historial.'
                                : 'El pago no fue aprobado. Puedes iniciar una nueva compra.';
                            await brick.unmount();
                            buttons.forEach(b => b.disabled = false);
                        } catch (error) {
                            message.textContent = error.message;
                            throw error;
                        }
                    }
                }
            });
        } catch (error) {
            message.textContent = error.message;
            buttons.forEach(b => b.disabled = false);
        }
    }));
})();
