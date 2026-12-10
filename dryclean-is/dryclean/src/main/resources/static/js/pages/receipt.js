/** Печатная квитанция по заказу. */
'use strict';

(async () => {
    if (!await initPage(['RECEPTIONIST', 'ADMIN'])) return;
    const id = param('id');
    document.getElementById('printBtn').addEventListener('click', () => window.print());
    document.getElementById('backBtn').href = '/staff/order.html?id=' + encodeURIComponent(id || '');
    try {
        const o = await api('GET', '/api/orders/' + encodeURIComponent(id));
        setChildren(document.getElementById('receipt'),
            el('div', { class: 'd-flex justify-content-between' },
                el('div', {}, el('h1', { class: 'h4 mb-0', text: 'Химчистка «ЧистоДом»' }), el('div', { class: 'small', text: o.branchAddress })),
                el('div', { class: 'text-end' }, el('div', { class: 'h5 mb-0', text: 'Квитанция № ' + o.orderNumber }), el('div', { class: 'small', text: 'от ' + fmtDate(o.createdAt) }))),
            el('hr'),
            el('p', { class: 'mb-1', text: 'Клиент: ' + o.clientName + ', тел. ' + o.clientPhone }),
            el('p', { class: 'mb-3', text: 'Дата готовности: ' + fmtDate(o.readyDate) + (o.urgent ? ' (срочный заказ)' : '') }),
            el('table', { class: 'table table-bordered table-sm' },
                el('thead', {}, el('tr', {}, ['№', 'Изделие', 'Услуга', 'Ткань / цвет', 'Дефекты', 'Кол-во', 'Цена', 'Сумма'].map(t => el('th', { text: t })))),
                el('tbody', {}, o.items.map((i, n) => el('tr', {},
                    el('td', { text: String(n + 1) }), el('td', { text: i.garmentType }), el('td', { text: i.serviceName }),
                    el('td', { text: [i.fabricName, i.colour].filter(Boolean).join(', ') || '—' }), el('td', { text: i.defects || '—' }),
                    el('td', { text: String(i.quantity) }), el('td', { text: money(i.price) }), el('td', { text: money(Number(i.price) * i.quantity) }))))),
            el('p', { class: 'mb-1', text: 'Срочность: ' + (o.urgent ? '+50%' : 'нет') + ' · Скидка: ' + o.discountPercent + '%' }),
            el('p', { class: 'mb-1 fs-5' }, 'Итого к оплате: ', el('strong', { text: money(o.totalAmount) })),
            el('p', { class: 'mb-4', text: 'Оплачено: ' + money(o.paidAmount) + ' · Остаток: ' + money(Number(o.totalAmount) - Number(o.paidAmount)) }),
            el('div', { class: 'row mt-5' },
                el('div', { class: 'col', text: 'Приёмщик: ____________ ' + (o.receptionistName || '') }),
                el('div', { class: 'col text-end', text: 'Клиент: ____________' })));
    } catch (e) {
        showAlert('alert', e.message);
    }
})();
