/** Модерация отзывов: публикация, скрытие, удаление. */
'use strict';

let reviewTable;

/** Загружает все отзывы. */
async function loadReviews() {
    try {
        reviewTable.setRows(await api('GET', '/api/reviews/all'));
    } catch (e) {
        showAlert('alert', e.message);
    }
}

/** Публикует или скрывает отзыв. */
async function moderate(r, published) {
    try {
        await api('PUT', '/api/reviews/' + r.id, { published });
        showAlert('alert', published ? 'Отзыв опубликован' : 'Отзыв скрыт', 'success');
        loadReviews();
    } catch (e) {
        showAlert('alert', e.message);
    }
}

/** Удаляет отзыв после подтверждения. */
async function removeReview(r) {
    if (!await confirmDialog('Удалить отзыв клиента ' + r.clientName + '?')) return;
    try {
        await api('DELETE', '/api/reviews/' + r.id);
        loadReviews();
    } catch (e) {
        showAlert('alert', e.message);
    }
}

(async () => {
    if (!await initPage(['ADMIN'])) return;
    const onlyHidden = document.getElementById('onlyHidden');
    reviewTable = createLocalTable({
        container: document.getElementById('reviews'),
        defaultSort: { key: 'createdAt', dir: 'desc' },
        searchKeys: ['clientName', 'text'],
        filter: r => !onlyHidden.checked || !r.published,
        columns: [
            { key: 'createdAt', title: 'Дата', sortable: true, render: r => fmtDate(r.createdAt) },
            { key: 'clientName', title: 'Клиент', sortable: true },
            { key: 'rating', title: 'Оценка', sortable: true, render: r => el('span', { class: 'rating', text: '★'.repeat(r.rating) }) },
            { key: 'text', title: 'Текст' },
            { key: 'published', title: 'Статус', render: r => r.published ? el('span', { class: 'badge bg-success', text: 'опубликован' }) : el('span', { class: 'badge bg-secondary', text: 'скрыт' }) },
            { key: '_a', title: '', render: r => el('div', { class: 'btn-group btn-group-sm' },
                r.published ? el('button', { type: 'button', class: 'btn btn-outline-secondary', text: 'Скрыть', onclick: () => moderate(r, false) })
                            : el('button', { type: 'button', class: 'btn btn-success', text: 'Опубликовать', onclick: () => moderate(r, true) }),
                el('button', { type: 'button', class: 'btn btn-outline-danger', text: 'Удалить', onclick: () => removeReview(r) })) }
        ]
    });
    onlyHidden.addEventListener('change', () => reviewTable.redraw());
    loadReviews();
})();
