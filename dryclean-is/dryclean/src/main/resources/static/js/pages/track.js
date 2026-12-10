/** Отслеживание заказа по номеру и телефону. */
'use strict';

/** Запрашивает статус заказа и показывает результат. */
async function track(number, phone) {
    const box = document.getElementById('result');
    try {
        const t = await api('GET', '/api/orders/track' + qs({ number, phone }));
        setChildren(box, el('div', { class: 'card' }, el('div', { class: 'card-body' },
            el('h2', { class: 'h5', text: 'Заказ ' + t.orderNumber }),
            el('p', { class: 'mb-1' }, 'Статус: ', statusBadge(t.status)),
            el('p', { class: 'mb-1', text: 'Дата оформления: ' + fmtDate(t.createdAt) }),
            el('p', { class: 'mb-0', text: 'Плановая дата готовности: ' + fmtDate(t.readyDate) }))));
    } catch (e) {
        showAlert(box, e.message, e.status === 404 ? 'warning' : 'danger');
    }
}

(async () => {
    await initPage();
    const form = document.getElementById('trackForm');
    if (param('number')) form.number.value = param('number');
    if (param('phone')) form.phone.value = param('phone');
    if (form.number.value && form.phone.value) track(form.number.value, form.phone.value);
    form.addEventListener('submit', e => {
        e.preventDefault();
        if (!validateForm(form)) return;
        track(form.number.value.trim(), form.phone.value.trim());
    });
})();
