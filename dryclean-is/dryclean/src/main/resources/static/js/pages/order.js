/**
 * Карточка заказа и форма оформления/редактирования.
 * Без id — новый заказ; с id — просмотр, смена статуса, оплата, выдача, квитанция.
 */
'use strict';

const ref = { services: [], fabrics: [], branches: [], customers: [] };

/** Загружает справочники для формы заказа. */
async function loadRefs() {
    const [s, f, b] = await Promise.all([
        api('GET', '/api/services?size=200&sort=name&all=true'), api('GET', '/api/fabrics'), api('GET', '/api/branches')]);
    ref.services = s.content;
    ref.fabrics = f;
    ref.branches = b;
    if (hasRole('RECEPTIONIST', 'ADMIN')) ref.customers = await api('GET', '/api/customers');
}

/** Создаёт <select> с вариантами. */
function selectOf(name, items, value, textFn, required, emptyText) {
    return el('select', { class: 'form-select form-select-sm', name, required },
        el('option', { value: '', text: emptyText || '—' }),
        items.map(i => el('option', { value: String(i.id), text: textFn(i), selected: String(i.id) === String(value ?? '') })));
}

/** Строка позиции заказа в форме. */
function itemRow(item) {
    item = item || {};
    const services = ref.services.filter(s => s.active || s.id === item.serviceId);
    const tr = el('tr', { class: 'item-row' },
        el('td', {}, selectOf('serviceId', services, item.serviceId, s => s.name + ' (' + money(s.price) + ')', true, 'Услуга')),
        el('td', {}, el('input', { class: 'form-control form-control-sm', name: 'garmentType', required: true, maxlength: '100', value: item.garmentType || '', placeholder: 'Пальто' })),
        el('td', {}, selectOf('fabricId', ref.fabrics, item.fabricId, f => f.name, false)),
        el('td', {}, el('input', { class: 'form-control form-control-sm', name: 'colour', maxlength: '50', value: item.colour || '' })),
        el('td', {}, el('input', { class: 'form-control form-control-sm', name: 'defects', maxlength: '500', value: item.defects || '' })),
        el('td', {}, el('input', { class: 'form-control form-control-sm w-90', type: 'number', name: 'quantity', min: '1', max: '100', required: true, value: String(item.quantity || 1) })),
        el('td', {}, el('button', { type: 'button', class: 'btn btn-sm btn-outline-danger', text: '✕', 'aria-label': 'Удалить позицию', onclick: () => { tr.remove(); preview(); } })));
    tr.addEventListener('input', preview);
    tr.addEventListener('change', preview);
    return tr;
}

/** Предварительный расчёт суммы в браузере (окончательно считает сервер). */
function preview() {
    const form = document.getElementById('orderForm');
    if (!form) return;
    let sum = 0;
    form.querySelectorAll('.item-row').forEach(r => {
        const s = ref.services.find(x => String(x.id) === r.querySelector('[name=serviceId]').value);
        if (s) sum += Number(s.price) * (parseInt(r.querySelector('[name=quantity]').value, 10) || 0);
    });
    if (form.urgent.checked) sum *= 1.5;
    sum *= (100 - (parseInt(form.discountPercent.value, 10) || 0)) / 100;
    document.getElementById('preview').textContent = money(sum);
}

/** Рисует форму нового заказа или редактирования существующего. */
function renderForm(order) {
    const view = document.getElementById('view');
    const tbody = el('tbody');
    (order ? order.items : [null]).forEach(i => tbody.append(itemRow(i)));
    const form = el('form', { id: 'orderForm', novalidate: true },
        el('div', { class: 'row g-3 mb-3' },
            el('div', { class: 'col-md-5' },
                el('label', { class: 'form-label', for: 'clientId', text: 'Клиент *' }),
                el('select', { class: 'form-select', id: 'clientId', name: 'clientId', required: true },
                    el('option', { value: '', text: 'Выберите клиента' }),
                    ref.customers.map(c => el('option', { value: String(c.id), text: c.fullName + ' (' + c.phone + ')', selected: order && order.clientId === c.id }))),
                el('div', { class: 'form-text' }, 'Нет в списке? ', el('a', { href: '/staff/customers.html', target: '_blank', text: 'Добавить клиента' }))),
            el('div', { class: 'col-md-4' },
                el('label', { class: 'form-label', for: 'branchId', text: 'Филиал *' }),
                selectOf('branchId', ref.branches, order ? order.branchId : '', b => b.address, true, 'Выберите филиал')),
            el('div', { class: 'col-md-3' },
                el('label', { class: 'form-label', for: 'discountPercent', text: 'Скидка, %' }),
                el('input', { class: 'form-control', type: 'number', id: 'discountPercent', name: 'discountPercent', min: '0', max: '50', value: String(order ? order.discountPercent : 0) }))),
        el('div', { class: 'form-check mb-3' },
            el('input', { class: 'form-check-input', type: 'checkbox', id: 'urgent', name: 'urgent', checked: order ? order.urgent : false }),
            el('label', { class: 'form-check-label', for: 'urgent', text: 'Срочный заказ (+50%)' })),
        el('h2', { class: 'h6', text: 'Позиции заказа' }),
        el('div', { class: 'table-responsive' }, el('table', { class: 'table table-sm' },
            el('thead', {}, el('tr', {}, ['Услуга *', 'Изделие *', 'Ткань', 'Цвет', 'Дефекты', 'Кол-во *', ''].map(t => el('th', { text: t })))), tbody)),
        el('button', { type: 'button', class: 'btn btn-sm btn-outline-secondary mb-3', text: '+ Позиция', onclick: () => { tbody.append(itemRow()); preview(); } }),
        el('div', { class: 'mb-3' },
            el('label', { class: 'form-label', for: 'comment', text: 'Комментарий' }),
            el('textarea', { class: 'form-control', id: 'comment', name: 'comment', maxlength: '1000', rows: '2' })),
        el('div', { class: 'd-flex align-items-center gap-3' },
            el('button', { type: 'submit', class: 'btn btn-dc', text: order ? 'Сохранить изменения' : 'Оформить заказ' }),
            order ? el('a', { class: 'btn btn-outline-secondary', href: '/staff/order.html?id=' + order.id, text: 'Отмена' }) : null,
            el('span', {}, 'Итого (предварительно): ', el('strong', { id: 'preview', text: '0 ₽' }))));
    form.comment.value = order && order.comment ? order.comment : '';
    form.addEventListener('input', preview);
    form.addEventListener('submit', async e => {
        e.preventDefault();
        if (!validateForm(form)) return;
        const items = [...form.querySelectorAll('.item-row')].map(r => ({
            serviceId: Number(r.querySelector('[name=serviceId]').value),
            garmentType: r.querySelector('[name=garmentType]').value.trim(),
            fabricId: r.querySelector('[name=fabricId]').value ? Number(r.querySelector('[name=fabricId]').value) : null,
            colour: r.querySelector('[name=colour]').value.trim() || null,
            defects: r.querySelector('[name=defects]').value.trim() || null,
            quantity: Number(r.querySelector('[name=quantity]').value)
        }));
        if (!items.length) { showAlert('alert', 'Добавьте хотя бы одну позицию'); return; }
        const body = {
            clientId: Number(form.clientId.value), branchId: Number(form.branchId.value), urgent: form.urgent.checked,
            discountPercent: Number(form.discountPercent.value || 0), comment: form.comment.value.trim() || null, items
        };
        try {
            const saved = order ? await api('PUT', '/api/orders/' + order.id, body) : await api('POST', '/api/orders', body);
            location.href = '/staff/order.html?id=' + saved.id + '&saved=1';
        } catch (err) {
            showAlert('alert', err.message);
        }
    });
    setChildren(view, el('h1', { class: 'h3 mb-3', text: order ? 'Редактирование заказа ' + order.orderNumber : 'Новый заказ' }), form);
    preview();
}

/** Выполняет действие над заказом и перерисовывает карточку. */
async function action(method, url, body, okMessage) {
    try {
        const o = await api(method, url, body);
        renderView(o);
        showAlert('alert', okMessage, 'success');
    } catch (e) {
        showAlert('alert', e.message);
    }
}

/** Рисует карточку заказа с доступными действиями. */
function renderView(o) {
    const isDesk = hasRole('RECEPTIONIST', 'ADMIN');
    const isTech = hasRole('TECHNICIAN', 'ADMIN');
    const debt = Number(o.totalAmount) - Number(o.paidAmount);
    const commentInput = el('input', { class: 'form-control', placeholder: 'Комментарий к смене статуса', maxlength: '500', 'aria-label': 'Комментарий' });
    const statusBtn = (status, text, cls) => el('button', {
        type: 'button', class: 'btn ' + (cls || 'btn-dc'), text,
        onclick: async () => {
            if (status === 'CANCELLED' && !await confirmDialog('Отменить заказ ' + o.orderNumber + '?', 'Отменить заказ')) return;
            action('POST', '/api/orders/' + o.id + '/status', { status, comment: commentInput.value.trim() || null }, 'Статус изменён: ' + STATUS_LABELS[status]);
        }
    });

    const actions = [];
    if (isDesk && o.status === 'REQUESTED') actions.push(statusBtn('ACCEPTED', 'Принять заказ'));
    if (isTech && o.status === 'ACCEPTED') actions.push(statusBtn('IN_PROGRESS', 'Взять в работу'));
    if (isTech && o.status === 'IN_PROGRESS') actions.push(statusBtn('READY', 'Готово'), statusBtn('DAMAGED', 'Повреждение', 'btn-outline-danger'));
    if (isDesk && ['REQUESTED', 'ACCEPTED'].includes(o.status)) actions.push(statusBtn('CANCELLED', 'Отменить', 'btn-outline-danger'));
    if (isDesk && ['READY', 'DAMAGED'].includes(o.status)) {
        actions.push(el('button', {
            type: 'button', class: 'btn btn-success', text: 'Выдать клиенту', disabled: debt > 0,
            title: debt > 0 ? 'Сначала примите оплату' : null,
            onclick: () => action('POST', '/api/orders/' + o.id + '/deliver', undefined, 'Заказ выдан клиенту')
        }));
    }

    let paymentBox = null;
    if (isDesk && !['CANCELLED', 'DELIVERED'].includes(o.status) && debt > 0) {
        const amount = el('input', { class: 'form-control', type: 'number', min: '0.01', step: '0.01', max: String(debt), value: debt.toFixed(2), required: true, 'aria-label': 'Сумма оплаты' });
        const payForm = el('form', { class: 'd-flex gap-2', novalidate: true }, amount, el('button', { type: 'submit', class: 'btn btn-outline-success text-nowrap', text: 'Принять оплату' }));
        payForm.addEventListener('submit', e => {
            e.preventDefault();
            if (!validateForm(payForm)) return;
            action('POST', '/api/orders/' + o.id + '/payment', { amount: Number(amount.value) }, 'Оплата принята');
        });
        paymentBox = el('div', { class: 'card card-body mb-3' }, el('h2', { class: 'h6', text: 'Оплата (остаток ' + money(debt) + ')' }), payForm);
    }

    const editable = isDesk && ['REQUESTED', 'ACCEPTED'].includes(o.status);
    setChildren(document.getElementById('view'),
        el('div', { class: 'd-flex flex-wrap justify-content-between align-items-center mb-3 gap-2' },
            el('h1', { class: 'h3 mb-0' }, 'Заказ ' + o.orderNumber + ' ', statusBadge(o.status), o.urgent ? el('span', { class: 'badge bg-warning text-dark ms-2', text: 'Срочно' }) : null),
            el('div', { class: 'd-flex gap-2' },
                editable ? el('button', { type: 'button', class: 'btn btn-outline-primary', text: 'Редактировать', onclick: () => renderForm(o) }) : null,
                isDesk ? el('a', { class: 'btn btn-outline-secondary', href: '/staff/receipt.html?id=' + o.id, text: 'Квитанция' }) : null)),
        el('div', { class: 'row g-3' },
            el('div', { class: 'col-lg-8' },
                el('div', { class: 'card card-body mb-3' },
                    el('dl', { class: 'row mb-0' },
                        el('dt', { class: 'col-sm-4', text: 'Клиент' }), el('dd', { class: 'col-sm-8', text: o.clientName + ', ' + o.clientPhone }),
                        el('dt', { class: 'col-sm-4', text: 'Филиал' }), el('dd', { class: 'col-sm-8', text: o.branchAddress }),
                        el('dt', { class: 'col-sm-4', text: 'Приёмщик' }), el('dd', { class: 'col-sm-8', text: o.receptionistName || '—' }),
                        el('dt', { class: 'col-sm-4', text: 'Создан' }), el('dd', { class: 'col-sm-8', text: fmtDateTime(o.createdAt) }),
                        el('dt', { class: 'col-sm-4', text: 'Дата сдачи' }), el('dd', { class: 'col-sm-8', text: fmtDate(o.dropOffDate) }),
                        el('dt', { class: 'col-sm-4', text: 'Готовность' }), el('dd', { class: 'col-sm-8', text: fmtDate(o.readyDate) }),
                        el('dt', { class: 'col-sm-4', text: 'Выдан' }), el('dd', { class: 'col-sm-8', text: fmtDateTime(o.deliveredAt) }),
                        el('dt', { class: 'col-sm-4', text: 'Комментарий' }), el('dd', { class: 'col-sm-8', text: o.comment || '—' }))),
                el('div', { class: 'table-responsive' }, el('table', { class: 'table table-sm bg-white' },
                    el('thead', { class: 'table-light' }, el('tr', {}, ['Услуга', 'Изделие', 'Ткань', 'Цвет', 'Дефекты', 'Кол-во', 'Цена', 'Сумма'].map(t => el('th', { text: t })))),
                    el('tbody', {}, o.items.map(i => el('tr', {},
                        el('td', { text: i.serviceName }), el('td', { text: i.garmentType }), el('td', { text: i.fabricName || '—' }),
                        el('td', { text: i.colour || '—' }), el('td', { text: i.defects || '—' }), el('td', { text: String(i.quantity) }),
                        el('td', { text: money(i.price) }), el('td', { text: money(Number(i.price) * i.quantity) })))))),
                el('p', {}, 'Скидка: ' + o.discountPercent + '% · Итого: ', el('strong', { text: money(o.totalAmount) }),
                    ' · Оплачено: ', el('strong', { class: debt > 0 ? 'text-danger' : 'text-success', text: money(o.paidAmount) }))),
            el('div', { class: 'col-lg-4' },
                actions.length ? el('div', { class: 'card card-body mb-3' }, el('h2', { class: 'h6', text: 'Действия' }), commentInput, el('div', { class: 'd-flex flex-wrap gap-2 mt-2' }, actions)) : null,
                paymentBox,
                el('div', { class: 'card card-body' }, el('h2', { class: 'h6', text: 'История статусов' }),
                    el('ul', { class: 'list-unstyled small mb-0 status-history' }, o.history.map(h => el('li', {},
                        statusBadge(h.status), ' ' + fmtDateTime(h.changedAt),
                        el('div', { class: 'text-muted', text: (h.changedBy || '') + (h.comment ? ': ' + h.comment : '') }))))))));
}

(async () => {
    if (!await initPage(['RECEPTIONIST', 'TECHNICIAN', 'ADMIN'])) return;
    try {
        await loadRefs();
        const id = param('id');
        if (id) {
            const o = await api('GET', '/api/orders/' + encodeURIComponent(id));
            renderView(o);
            if (param('saved')) showAlert('alert', 'Заказ сохранён', 'success');
        } else if (hasRole('RECEPTIONIST', 'ADMIN')) {
            renderForm(null);
        } else {
            location.href = '/staff/queue.html';
        }
    } catch (e) {
        showAlert('alert', e.message, e.status === 404 ? 'warning' : 'danger');
    }
})();
