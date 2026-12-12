/** Калькулятор стоимости: расчёт в браузере, ничего не сохраняется. */
'use strict';

let calcServices = [];

/** Добавляет строку «услуга + количество». */
function addCalcRow() {
    const select = el('select', { class: 'form-select', 'aria-label': 'Услуга' },
        el('option', { value: '', text: 'Выберите услугу' }),
        calcServices.map(s => el('option', { value: String(s.id), text: s.name + ' — от ' + money(s.price) })));
    const qty = el('input', { type: 'number', class: 'form-control w-90', min: '1', max: '100', value: '1', 'aria-label': 'Количество' });
    const row = el('div', { class: 'd-flex gap-2 mb-2 calc-row' }, select, qty,
        el('button', { type: 'button', class: 'btn btn-outline-danger', text: '✕', 'aria-label': 'Удалить', onclick: () => { row.remove(); recalc(); } }));
    select.addEventListener('change', recalc);
    qty.addEventListener('input', recalc);
    document.getElementById('calcRows').append(row);
}

/** Пересчитывает итог: сумма × 1,5 при срочности; срок — максимум среди услуг. */
function recalc() {
    let subtotal = 0, days = 0;
    document.querySelectorAll('.calc-row').forEach(r => {
        const s = calcServices.find(x => String(x.id) === r.querySelector('select').value);
        const q = Math.max(0, Math.min(100, parseInt(r.querySelector('input').value, 10) || 0));
        if (s) { subtotal += Number(s.price) * q; days = Math.max(days, s.turnaroundDays); }
    });
    const urgent = document.getElementById('urgent').checked;
    const fee = urgent ? subtotal * 0.5 : 0;
    if (urgent && days) days = Math.max(1, Math.ceil(days / 2));
    document.getElementById('subtotal').textContent = money(subtotal);
    document.getElementById('urgentFee').textContent = money(fee);
    document.getElementById('total').textContent = money(subtotal + fee);
    document.getElementById('days').textContent = days ? days + ' дн.' : '—';
}

(async () => {
    await initPage();
    if (currentUser && currentUser.role !== 'CLIENT') document.getElementById('orderBtn').classList.add('d-none');
    try {
        calcServices = (await api('GET', '/api/services?size=200&sort=name')).content;
    } catch (e) {
        showAlert('alert', e.message);
    }
    addCalcRow();
    document.getElementById('addRow').addEventListener('click', addCalcRow);
    document.getElementById('urgent').addEventListener('change', recalc);
})();
