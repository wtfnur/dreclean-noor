/** Страница опубликованных отзывов. */
'use strict';

(async () => {
    await initPage();
    if (!hasRole('CLIENT')) {
        const btn = document.getElementById('writeReview');
        if (currentUser) btn.classList.add('d-none');
        else btn.href = '/login.html?next=' + encodeURIComponent('/account/index.html#review');
    }
    try {
        const list = await api('GET', '/api/reviews');
        setChildren(document.getElementById('reviews'), list.length ? list.map(r => el('div', { class: 'col-md-6' },
            el('div', { class: 'card h-100' }, el('div', { class: 'card-body' },
                el('div', { class: 'rating', text: '★'.repeat(r.rating) + '☆'.repeat(5 - r.rating) }),
                el('p', { class: 'mt-2', text: r.text }),
                el('div', { class: 'small text-muted', text: r.clientName + ', ' + fmtDate(r.createdAt) }))))) :
            el('p', { class: 'text-muted', text: 'Пока нет отзывов' }));
    } catch (e) {
        showAlert('alert', e.message);
    }
})();
