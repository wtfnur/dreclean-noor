/** Статистика за период: сводка, графики Chart.js, таблицы и экспорт в CSV. */
'use strict';

const charts = {};

/** Пересоздаёт график на canvas. */
function drawChart(id, config) {
    if (charts[id]) charts[id].destroy();
    charts[id] = new Chart(document.getElementById(id), config);
}

/** Карточка сводного показателя. */
function statCard(title, value) {
    return el('div', { class: 'col-6 col-lg' }, el('div', { class: 'card text-center h-100' }, el('div', { class: 'card-body' },
        el('div', { class: 'small text-muted', text: title }), el('div', { class: 'fs-5 fw-bold', text: value }))));
}

/** Загружает статистику и рисует графики и таблицы. */
async function loadStats() {
    const from = document.getElementById('from').value, to = document.getElementById('to').value;
    document.getElementById('csvBtn').href = '/api/stats/export.csv' + qs({ from, to });
    try {
        clearAlert('alert');
        const s = await api('GET', '/api/stats' + qs({ from, to }));
        setChildren(document.getElementById('summary'),
            statCard('Заказов', String(s.summary.ordersCount)), statCard('Выручка', money(s.summary.revenue)),
            statCard('Средний чек', money(s.summary.avgOrder)), statCard('Минимальный', money(s.summary.minOrder)),
            statCard('Максимальный', money(s.summary.maxOrder)));

        const palette = ['#6c757d', '#0dcaf0', '#0d6efd', '#198754', '#212529', '#adb5bd', '#dc3545'];
        drawChart('statusChart', {
            type: 'pie',
            data: { labels: s.byStatus.map(x => STATUS_LABELS[x.key] || x.key),
                datasets: [{ data: s.byStatus.map(x => x.count), backgroundColor: s.byStatus.map(x => palette[Object.keys(STATUS_LABELS).indexOf(x.key)] || '#999') }] },
            options: { maintainAspectRatio: false, plugins: { legend: { position: 'right' } } }
        });
        renderTable(document.getElementById('statusTable'), [
            { key: 'key', title: 'Статус', render: x => STATUS_LABELS[x.key] || x.key }, { key: 'count', title: 'Заказов' }], s.byStatus);

        drawChart('monthChart', {
            type: 'bar',
            data: { labels: s.revenueByMonth.map(m => m.month),
                datasets: [{ label: 'Выручка, ₽', data: s.revenueByMonth.map(m => Number(m.revenue)), backgroundColor: '#0d6e6e' }] },
            options: { maintainAspectRatio: false, scales: { y: { beginAtZero: true } } }
        });
        renderTable(document.getElementById('monthTable'), [
            { key: 'month', title: 'Месяц' }, { key: 'revenue', title: 'Выручка', render: m => money(m.revenue) }, { key: 'orders', title: 'Заказов' }], s.revenueByMonth);

        drawChart('topChart', {
            type: 'bar',
            data: { labels: s.topServices.map(t => t.name), datasets: [{ label: 'Заказов', data: s.topServices.map(t => t.orders), backgroundColor: '#2a9d8f' }] },
            options: { indexAxis: 'y', maintainAspectRatio: false, scales: { x: { beginAtZero: true, ticks: { precision: 0 } } } }
        });
        renderTable(document.getElementById('topTable'), [
            { key: 'name', title: 'Услуга' }, { key: 'orders', title: 'Заказов' }, { key: 'quantity', title: 'Вещей' }], s.topServices);

        renderTable(document.getElementById('timeTable'), [
            { key: 'branch', title: 'Филиал' },
            { key: 'avgHours', title: 'Среднее время', render: b => b.avgHours + ' ч (' + (b.avgHours / 24).toFixed(1) + ' дн.)' },
            { key: 'orders', title: 'Заказов' }], s.processingTime);
    } catch (e) {
        showAlert('alert', e.message);
    }
}

(async () => {
    if (!await initPage(['ADMIN'])) return;
    const to = todayIso();
    const d = new Date(); d.setFullYear(d.getFullYear() - 1);
    document.getElementById('to').value = to;
    document.getElementById('from').value = d.toISOString().substring(0, 10);
    document.getElementById('period').addEventListener('submit', e => {
        e.preventDefault();
        if (!validateForm(e.target)) return;
        loadStats();
    });
    loadStats();
})();
