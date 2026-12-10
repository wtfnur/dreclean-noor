/** Таблица заказов: многокритериальный фильтр, сортировка и пагинация на сервере. */
'use strict';

const ordersState = { page: 0, size: 10, sort: { key: 'date', dir: 'desc' } };

/** Загружает заказы с текущими фильтрами. */
async function loadOrders() {
    const params = {
        number: document.getElementById('fNumber').value.trim(),
        client: document.getElementById('fClient').value.trim(),
        status: document.getElementById('fStatus').value,
        branch: document.getElementById('fBranch').value,
        from: document.getElementById('fFrom').value,
        to: document.getElementById('fTo').value,
        sort: ordersState.sort.key + ',' + ordersState.sort.dir,
        page: ordersState.page, size: ordersState.size
    };
    try {
        clearAlert('alert');
        const data = await api('GET', '/api/orders' + qs(params));
        renderTable(document.getElementById('orders'), [
            { key: 'number', title: 'Номер', sortable: true, render: o => o.orderNumber },
            { key: 'date', title: 'Дата', sortable: true, render: o => fmtDate(o.createdAt) },
            { key: 'client', title: 'Клиент', render: o => el('div', {}, el('div', { text: o.clientName }), el('div', { class: 'small text-muted', text: o.clientPhone })) },
            { key: 'branch', title: 'Филиал', render: o => o.branchAddress },
            { key: 'status', title: 'Статус', sortable: true, render: o => statusBadge(o.status) },
            { key: 'total', title: 'Сумма', sortable: true, render: o => money(o.totalAmount) },
            { key: 'paid', title: 'Оплачено', render: o => money(o.paidAmount) },
            { key: 'ready', title: 'Готовность', sortable: true, render: o => fmtDate(o.readyDate) },
            { key: '_a', title: '', render: o => el('a', { class: 'btn btn-sm btn-outline-primary', href: '/staff/order.html?id=' + o.id, text: 'Открыть' }) }
        ], data.content, ordersState.sort, key => {
            ordersState.sort = { key, dir: ordersState.sort.key === key && ordersState.sort.dir === 'asc' ? 'desc' : 'asc' };
            loadOrders();
        }, 'Заказы не найдены');
        renderPager(document.getElementById('pager'), data.page, data.totalPages, data.totalElements, ordersState.size,
            p => { ordersState.page = p; loadOrders(); }, s => { ordersState.size = s; ordersState.page = 0; loadOrders(); });
    } catch (e) {
        showAlert('alert', e.message);
    }
}

(async () => {
    if (!await initPage(['RECEPTIONIST', 'ADMIN'])) return;
    const st = document.getElementById('fStatus');
    Object.entries(STATUS_LABELS).forEach(([k, v]) => st.append(el('option', { value: k, text: v })));
    if (param('status')) st.value = param('status');
    if (param('client')) document.getElementById('fClient').value = param('client');
    const br = document.getElementById('fBranch');
    (await api('GET', '/api/branches')).forEach(b => br.append(el('option', { value: String(b.id), text: b.address })));
    let timer;
    const form = document.getElementById('filters');
    form.addEventListener('input', () => { clearTimeout(timer); timer = setTimeout(() => { ordersState.page = 0; loadOrders(); }, 300); });
    form.addEventListener('reset', () => setTimeout(() => { ordersState.page = 0; loadOrders(); }, 0));
    form.addEventListener('submit', e => e.preventDefault());
    loadOrders();
})();
