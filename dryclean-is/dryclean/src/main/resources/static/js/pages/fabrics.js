/** Публичный справочник по уходу за тканями с поиском. */
'use strict';

let allFabrics = [];

/** Отображает карточки тканей, отфильтрованные по строке поиска. */
function drawFabrics() {
    const q = document.getElementById('q').value.trim().toLowerCase();
    const list = allFabrics.filter(f => !q || f.name.toLowerCase().includes(q) || (f.careRecommendations || '').toLowerCase().includes(q));
    setChildren(document.getElementById('fabrics'), list.length ? list.map(f => el('div', { class: 'col-md-6 col-lg-4' },
        el('div', { class: 'card h-100' }, el('div', { class: 'card-body' },
            el('h2', { class: 'h6', text: f.name }),
            el('p', { class: 'small mb-0', text: f.careRecommendations || 'Рекомендации не указаны' }))))) :
        el('p', { class: 'text-muted', text: 'Ничего не найдено' }));
}

(async () => {
    await initPage();
    try {
        allFabrics = await api('GET', '/api/fabrics');
        drawFabrics();
    } catch (e) {
        showAlert('alert', e.message);
    }
    document.getElementById('q').addEventListener('input', drawFabrics);
})();
