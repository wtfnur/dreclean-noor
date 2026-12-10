/** Входящие приёмщика: новые онлайн-заявки и обратные звонки. */
'use strict';

/** Загружает онлайн-заявки в статусе REQUESTED. */
async function loadRequests() {
    try {
        const data = await api('GET', '/api/orders' + qs({ status: 'REQUESTED', size: 50, sort: 'date' }));
        renderTable(document.getElementById('requests'), [
            { key: 'orderNumber', title: 'Номер' },
            { key: 'createdAt', title: 'Создана', render: o => fmtDateTime(o.createdAt) },
            { key: 'clientName', title: 'Клиент', render: o => el('div', {}, el('div', { text: o.clientName }), el('div', { class: 'small text-muted', text: o.clientPhone })) },
            { key: 'dropOffDate', title: 'Сдача', render: o => fmtDate(o.dropOffDate) },
            { key: 'totalAmount', title: 'Сумма', render: o => money(o.totalAmount) },
            { key: '_a', title: '', render: o => el('a', { class: 'btn btn-sm btn-dc', href: '/staff/order.html?id=' + o.id, text: 'Открыть' }) }
        ], data.content, null, null, 'Новых заявок нет');
    } catch (e) {
        showAlert('alert', e.message);
    }
}

/** Загружает заявки на обратный звонок. */
async function loadCallbacks() {
    try {
        const onlyNew = document.getElementById('onlyNew').checked;
        const list = (await api('GET', '/api/callbacks')).filter(c => !onlyNew || !c.handled);
        renderTable(document.getElementById('callbacks'), [
            { key: 'createdAt', title: 'Дата', render: c => fmtDateTime(c.createdAt) },
            { key: 'name', title: 'Имя', render: c => el('div', {}, el('div', { text: c.name }), el('div', { class: 'small', text: c.phone }), c.comment ? el('div', { class: 'small text-muted', text: c.comment }) : null) },
            { key: '_a', title: '', render: c => c.handled
                ? el('button', { type: 'button', class: 'btn btn-sm btn-outline-secondary', text: 'Вернуть', onclick: () => setHandled(c, false) })
                : el('button', { type: 'button', class: 'btn btn-sm btn-success', text: 'Обработано', onclick: () => setHandled(c, true) }) }
        ], list, null, null, 'Заявок нет');
    } catch (e) {
        showAlert('alert', e.message);
    }
}

/** Отмечает звонок обработанным. */
async function setHandled(c, handled) {
    try {
        await api('PUT', '/api/callbacks/' + c.id, { handled });
        loadCallbacks();
    } catch (e) {
        showAlert('alert', e.message);
    }
}

(async () => {
    if (!await initPage(['RECEPTIONIST', 'ADMIN'])) return;
    document.getElementById('onlyNew').addEventListener('change', loadCallbacks);
    loadRequests();
    loadCallbacks();
})();
