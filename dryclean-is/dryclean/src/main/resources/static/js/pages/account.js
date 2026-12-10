/** Личный кабинет клиента: мои заказы с фильтрами, отмена заявки, профиль, отзыв. */
'use strict';

/** Загружает заказы клиента с фильтрами по статусу и дате. */
async function loadMyOrders() {
    const params = { status: document.getElementById('fStatus').value, from: document.getElementById('fFrom').value, to: document.getElementById('fTo').value };
    try {
        const list = await api('GET', '/api/my/orders' + qs(params));
        const table = createLocalTable({
            container: document.getElementById('orders'),
            defaultSort: { key: 'createdAt', dir: 'desc' },
            columns: [
                { key: 'orderNumber', title: 'Номер', sortable: true },
                { key: 'createdAt', title: 'Дата', sortable: true, render: o => fmtDate(o.createdAt) },
                { key: 'branchAddress', title: 'Филиал' },
                { key: 'status', title: 'Статус', sortable: true, render: o => statusBadge(o.status) },
                { key: 'totalAmount', title: 'Сумма', sortable: true, render: o => money(o.totalAmount) },
                { key: 'readyDate', title: 'Готовность', sortable: true, render: o => fmtDate(o.readyDate) },
                { key: '_a', title: '', render: o => el('div', { class: 'btn-group btn-group-sm' },
                    el('button', { type: 'button', class: 'btn btn-outline-primary', text: 'Подробнее', onclick: () => showDetails(o) }),
                    o.status === 'REQUESTED' ? el('button', { type: 'button', class: 'btn btn-outline-danger', text: 'Отменить', onclick: () => cancelOrder(o) }) : null) }
            ]
        });
        table.setRows(list.map(o => ({ ...o, totalAmount: Number(o.totalAmount) })));
    } catch (e) {
        showAlert('alert', e.message);
    }
}

/** Показывает позиции и историю заказа. */
function showDetails(o) {
    setChildren(document.getElementById('orderDetails'), el('div', { class: 'card' }, el('div', { class: 'card-body' },
        el('h2', { class: 'h5' }, 'Заказ ' + o.orderNumber + ' ', statusBadge(o.status)),
        el('table', { class: 'table table-sm' },
            el('thead', {}, el('tr', {}, ['Услуга', 'Изделие', 'Кол-во', 'Цена'].map(t => el('th', { text: t })))),
            el('tbody', {}, o.items.map(i => el('tr', {}, el('td', { text: i.serviceName }), el('td', { text: i.garmentType }), el('td', { text: String(i.quantity) }), el('td', { text: money(i.price) }))))),
        el('p', { class: 'mb-1' }, 'Итого: ', el('strong', { text: money(o.totalAmount) }), ' · оплачено: ' + money(o.paidAmount)),
        o.comment ? el('p', { class: 'small text-muted', text: 'Комментарий: ' + o.comment }) : null,
        el('h3', { class: 'h6 mt-3', text: 'История' }),
        el('ul', { class: 'small status-history' }, o.history.map(h => el('li', {}, fmtDateTime(h.changedAt) + ' — ', statusBadge(h.status), ' ' + (h.comment || '')))))));
}

/** Отменяет заявку после подтверждения. */
async function cancelOrder(o) {
    if (!await confirmDialog('Отменить заявку ' + o.orderNumber + '?', 'Отменить заявку')) return;
    try {
        await api('POST', '/api/my/orders/' + o.id + '/cancel');
        showAlert('alert', 'Заявка отменена', 'success');
        loadMyOrders();
    } catch (e) {
        showAlert('alert', e.message);
    }
}

(async () => {
    if (!await initPage(['CLIENT'])) return;
    const st = document.getElementById('fStatus');
    Object.entries(STATUS_LABELS).forEach(([k, v]) => st.append(el('option', { value: k, text: v })));
    ['fStatus', 'fFrom', 'fTo'].forEach(id => document.getElementById(id).addEventListener('change', loadMyOrders));
    loadMyOrders();

    // Профиль
    const pf = document.getElementById('profileForm');
    pf.fullName.value = currentUser.fullName;
    pf.phone.value = currentUser.phone;
    pf.email.value = currentUser.email;
    pf.addEventListener('submit', async e => {
        e.preventDefault();
        if (!validateForm(pf)) return;
        try {
            currentUser = await api('PUT', '/api/my/profile', formData(pf));
            pf.password.value = '';
            renderHeader();
            showAlert('profileAlert', 'Профиль сохранён', 'success');
        } catch (err) {
            showFieldErrors(pf, err.fields);
            showAlert('profileAlert', err.message);
        }
    });

    // Отзыв
    const rf = document.getElementById('reviewForm');
    rf.addEventListener('submit', async e => {
        e.preventDefault();
        if (!validateForm(rf)) return;
        try {
            await api('POST', '/api/my/reviews', { rating: Number(rf.rating.value), text: rf.text.value.trim() });
            rf.reset();
            showAlert('reviewAlert', 'Спасибо! Отзыв появится на сайте после модерации.', 'success');
        } catch (err) {
            showAlert('reviewAlert', err.message);
        }
    });
    if (location.hash === '#review') bootstrap.Tab.getOrCreateInstance(document.getElementById('reviewTabBtn')).show();
})();
