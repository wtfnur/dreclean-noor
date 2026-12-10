/** Каталог услуг: поиск, фильтр по категории и цене, сортировка, пагинация (на сервере). */
'use strict';

const catalogState = { page: 0, size: 10 };

/** Загружает и отображает страницу каталога с текущими фильтрами. */
async function loadCatalog() {
    const params = {
        q: document.getElementById('q').value.trim(),
        category: document.getElementById('category').value,
        minPrice: document.getElementById('minPrice').value,
        maxPrice: document.getElementById('maxPrice').value,
        sort: document.getElementById('sort').value,
        page: catalogState.page, size: catalogState.size
    };
    try {
        clearAlert('alert');
        const data = await api('GET', '/api/services' + qs(params));
        const columns = [
            { key: 'name', title: 'Услуга', render: s => el('div', {}, el('div', { class: 'fw-semibold', text: s.name }), el('div', { class: 'small text-muted', text: s.description || '' })) },
            { key: 'categoryName', title: 'Категория' },
            { key: 'price', title: 'Цена', render: s => 'от ' + money(s.price) },
            { key: 'turnaroundDays', title: 'Срок', render: s => s.turnaroundDays + ' дн.' }
        ];
        renderTable(document.getElementById('services'), columns, data.content, null, null, 'Услуги не найдены');
        renderPager(document.getElementById('pager'), data.page, data.totalPages, data.totalElements, catalogState.size,
            p => { catalogState.page = p; loadCatalog(); },
            s => { catalogState.size = s; catalogState.page = 0; loadCatalog(); });
    } catch (e) {
        showAlert('alert', e.message);
    }
}

(async () => {
    await initPage();
    const cats = await api('GET', '/api/categories');
    const sel = document.getElementById('category');
    cats.forEach(c => sel.append(el('option', { value: String(c.id), text: c.name })));
    let timer;
    document.getElementById('filters').addEventListener('input', () => {
        clearTimeout(timer);
        timer = setTimeout(() => { catalogState.page = 0; loadCatalog(); }, 300);
    });
    document.getElementById('filters').addEventListener('submit', e => e.preventDefault());
    loadCatalog();
})();
