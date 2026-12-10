/** Главная страница: форма отслеживания, популярные услуги, последние отзывы. */
'use strict';

/** Рисует карточку отзыва. */
function reviewCard(r) {
    return el('div', { class: 'col-md-4' }, el('div', { class: 'card h-100' }, el('div', { class: 'card-body' },
        el('div', { class: 'rating', text: '★'.repeat(r.rating) + '☆'.repeat(5 - r.rating) }),
        el('p', { class: 'card-text mt-2', text: r.text }),
        el('div', { class: 'small text-muted', text: r.clientName + ', ' + fmtDate(r.createdAt) }))));
}

(async () => {
    await initPage();
    document.getElementById('trackForm').addEventListener('submit', e => {
        e.preventDefault();
        const f = e.target;
        if (!validateForm(f)) return;
        location.href = '/track.html' + qs({ number: f.number.value.trim(), phone: f.phone.value.trim() });
    });
    try {
        const page = await api('GET', '/api/services' + qs({ size: 6, sort: 'price' }));
        setChildren(document.getElementById('popular'), page.content.map(s => el('div', { class: 'col-sm-6 col-lg-4' },
            el('div', { class: 'card card-service h-100' }, el('div', { class: 'card-body' },
                el('div', { class: 'small text-muted', text: s.categoryName }),
                el('h3', { class: 'h6 card-title', text: s.name }),
                el('div', {}, 'от ', el('strong', { text: money(s.price) }), ' · ', s.turnaroundDays + ' дн.'))))));
        const reviews = await api('GET', '/api/reviews');
        setChildren(document.getElementById('latestReviews'), reviews.slice(0, 3).map(reviewCard));
    } catch (e) {
        showAlert(document.getElementById('popular'), e.message);
    }
})();
