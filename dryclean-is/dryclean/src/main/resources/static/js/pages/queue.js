/** Очередь работ мастера: заказы «Принят» и «В работе», смена статуса с комментарием. */
'use strict';

const queueState = { page: 0, size: 10 };

/** Следующие статусы, доступные мастеру. */
const TECH_NEXT = { ACCEPTED: ['IN_PROGRESS'], IN_PROGRESS: ['READY', 'DAMAGED'] };

/** Загружает очередь с фильтрами по филиалу и дате готовности. */
async function loadQueue() {
    const status = document.getElementById('fStatus').value;
    const params = {
        status: status ? [status] : ['ACCEPTED', 'IN_PROGRESS'],
        branch: document.getElementById('fBranch').value,
        readyTo: document.getElementById('fReady').value,
        sort: 'ready,asc', page: queueState.page, size: queueState.size
    };
    try {
        const data = await api('GET', '/api/orders' + qs(params));
        const canChange = hasRole('TECHNICIAN', 'ADMIN');
        renderTable(document.getElementById('queue'), [
            { key: 'orderNumber', title: 'Номер', render: o => el('a', { href: '/staff/order.html?id=' + o.id, text: o.orderNumber }) },
            { key: 'readyDate', title: 'Готовность', render: o => el('span', { class: o.readyDate && o.readyDate < todayIso() ? 'text-danger fw-bold' : '', text: fmtDate(o.readyDate) }) },
            { key: 'urgent', title: 'Срочно', render: o => o.urgent ? el('span', { class: 'badge bg-warning text-dark', text: 'Срочно' }) : '' },
            { key: 'branchAddress', title: 'Филиал' },
            { key: 'status', title: 'Статус', render: o => statusBadge(o.status) },
            { key: '_a', title: 'Действие', render: o => canChange ? statusControls(o) : el('span', { class: 'text-muted small', text: 'просмотр' }) }
        ], data.content, null, null, 'Очередь пуста');
        renderPager(document.getElementById('pager'), data.page, data.totalPages, data.totalElements, queueState.size,
            p => { queueState.page = p; loadQueue(); }, s => { queueState.size = s; queueState.page = 0; loadQueue(); });
    } catch (e) {
        showAlert('alert', e.message);
    }
}

/** Элементы управления статусом: комментарий и кнопки допустимых переходов. */
function statusControls(o) {
    const comment = el('input', { class: 'form-control form-control-sm', placeholder: 'Комментарий', maxlength: '500', 'aria-label': 'Комментарий' });
    const buttons = (TECH_NEXT[o.status] || []).map(s => el('button', {
        type: 'button', class: 'btn btn-sm ' + (s === 'DAMAGED' ? 'btn-outline-danger' : 'btn-dc'), text: '→ ' + STATUS_LABELS[s],
        onclick: async () => {
            if (s === 'DAMAGED' && !comment.value.trim()) { showAlert('alert', 'Опишите повреждение в комментарии', 'warning'); comment.focus(); return; }
            try {
                await api('POST', '/api/orders/' + o.id + '/status', { status: s, comment: comment.value.trim() || null });
                showAlert('alert', 'Заказ ' + o.orderNumber + ': статус «' + STATUS_LABELS[s] + '»', 'success');
                loadQueue();
            } catch (e) {
                showAlert('alert', e.message);
            }
        }
    }));
    return el('div', { class: 'd-flex gap-1 flex-wrap' }, comment, buttons);
}

(async () => {
    if (!await initPage(['TECHNICIAN', 'ADMIN', 'RECEPTIONIST'])) return;
    const br = document.getElementById('fBranch');
    (await api('GET', '/api/branches')).forEach(b => br.append(el('option', { value: String(b.id), text: b.address })));
    document.getElementById('filters').addEventListener('change', () => { queueState.page = 0; loadQueue(); });
    loadQueue();
})();
