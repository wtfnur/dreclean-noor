/** Онлайн-заявка клиента: выбор услуг, филиала, даты сдачи. */
'use strict';

let reqServices = [];

/** Добавляет строку услуги в заявку. */
function addItemRow() {
    const select = el('select', { class: 'form-select', required: true, 'aria-label': 'Услуга' },
        el('option', { value: '', text: 'Выберите услугу' }),
        reqServices.map(s => el('option', { value: String(s.id), text: s.name + ' — от ' + money(s.price) })));
    const qty = el('input', { type: 'number', class: 'form-control w-90', min: '1', max: '100', value: '1', required: true, 'aria-label': 'Количество' });
    const row = el('div', { class: 'd-flex gap-2 mb-2 item-row' }, select, qty,
        el('button', { type: 'button', class: 'btn btn-outline-danger', text: '✕', 'aria-label': 'Удалить', onclick: () => { row.remove(); estimate(); } }));
    select.addEventListener('change', estimate);
    qty.addEventListener('input', estimate);
    document.getElementById('items').append(row);
}

/** Считает ориентировочную стоимость. */
function estimate() {
    let sum = 0;
    document.querySelectorAll('.item-row').forEach(r => {
        const s = reqServices.find(x => String(x.id) === r.querySelector('select').value);
        if (s) sum += Number(s.price) * (parseInt(r.querySelector('input').value, 10) || 0);
    });
    document.getElementById('estimate').textContent = money(sum);
}

(async () => {
    if (!await initPage(['CLIENT'])) return;
    const [services, branches] = await Promise.all([api('GET', '/api/services?size=200&sort=name'), api('GET', '/api/branches')]);
    reqServices = services.content;
    const bs = document.getElementById('branchId');
    branches.forEach(b => bs.append(el('option', { value: String(b.id), text: b.address })));
    const date = document.getElementById('dropOffDate');
    date.min = todayIso();
    date.value = todayIso();
    addItemRow();
    document.getElementById('addItem').addEventListener('click', addItemRow);

    const form = document.getElementById('requestForm');
    form.addEventListener('submit', async e => {
        e.preventDefault();
        if (!validateForm(form)) return;
        const items = [...document.querySelectorAll('.item-row')].map(r => ({
            serviceId: Number(r.querySelector('select').value), quantity: Number(r.querySelector('input').value)
        }));
        if (!items.length) { showAlert('alert', 'Добавьте хотя бы одну услугу'); return; }
        try {
            const o = await api('POST', '/api/my/orders', {
                branchId: Number(form.branchId.value), dropOffDate: form.dropOffDate.value,
                comment: form.comment.value.trim() || null, items
            });
            showAlert('alert', 'Заявка ' + o.orderNumber + ' отправлена. Сумма: ' + money(o.totalAmount) + '. Ждём вас в филиале!', 'success');
            form.reset();
            setChildren(document.getElementById('items'));
            addItemRow();
            date.value = todayIso();
            estimate();
        } catch (err) {
            showAlert('alert', err.message);
        }
    });
})();
