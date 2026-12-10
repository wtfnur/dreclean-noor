/** Админка справочников: услуги, категории, ткани, филиалы, FAQ. */
'use strict';

(async () => {
    if (!await initPage(['ADMIN'])) return;

    /** Варианты категорий для выпадающего списка. */
    const categoryOptions = async () => (await api('GET', '/api/categories')).map(c => ({ value: c.id, text: c.name }));

    const catFilter = el('select', { class: 'form-select', 'aria-label': 'Фильтр по категории' }, el('option', { value: '', text: 'Все категории' }));
    (await api('GET', '/api/categories')).forEach(c => catFilter.append(el('option', { value: String(c.id), text: c.name })));
    const services = createCrud({
        container: document.getElementById('tServices'), title: 'услуга',
        listUrl: '/api/services?size=200&all=true&sort=name', baseUrl: '/api/services',
        searchKeys: ['name', 'description', 'categoryName'], defaultSort: { key: 'categoryName', dir: 'asc' },
        filters: [catFilter], filter: s => !catFilter.value || String(s.categoryId) === catFilter.value,
        mapRow: s => ({ ...s, price: Number(s.price) }),
        columns: [
            { key: 'name', title: 'Услуга', sortable: true },
            { key: 'categoryName', title: 'Категория', sortable: true },
            { key: 'price', title: 'Цена от', sortable: true, render: s => money(s.price) },
            { key: 'turnaroundDays', title: 'Срок, дн.', sortable: true },
            { key: 'active', title: 'Активна', render: s => s.active ? '✔' : el('span', { class: 'text-muted', text: 'нет' }) }
        ],
        fields: [
            { name: 'categoryId', label: 'Категория', type: 'select', required: true, options: categoryOptions },
            { name: 'name', label: 'Название', required: true, maxlength: '150' },
            { name: 'description', label: 'Описание', type: 'textarea', maxlength: '1000' },
            { name: 'price', label: 'Цена, ₽', type: 'number', required: true, min: '0', step: '0.01' },
            { name: 'turnaroundDays', label: 'Срок, дней', type: 'number', required: true, min: '1', max: '60' },
            { name: 'active', label: 'Активна (показывается в каталоге)', type: 'checkbox', default: true }
        ],
        beforeSave: body => { body.categoryId = Number(body.categoryId); }
    });
    catFilter.addEventListener('change', () => services.table.redraw());

    createCrud({
        container: document.getElementById('tCategories'), title: 'категория', listUrl: '/api/categories', baseUrl: '/api/categories',
        searchKeys: ['name'], defaultSort: { key: 'name', dir: 'asc' },
        columns: [{ key: 'name', title: 'Название', sortable: true }],
        fields: [{ name: 'name', label: 'Название', required: true, maxlength: '100' }]
    });

    createCrud({
        container: document.getElementById('tFabrics'), title: 'ткань', listUrl: '/api/fabrics', baseUrl: '/api/fabrics',
        searchKeys: ['name', 'careRecommendations'], defaultSort: { key: 'name', dir: 'asc' },
        columns: [{ key: 'name', title: 'Ткань', sortable: true }, { key: 'careRecommendations', title: 'Рекомендации' }],
        fields: [
            { name: 'name', label: 'Название', required: true, maxlength: '100' },
            { name: 'careRecommendations', label: 'Рекомендации по уходу', type: 'textarea', maxlength: '2000' }
        ]
    });

    createCrud({
        container: document.getElementById('tBranches'), title: 'филиал', labelKey: 'address', listUrl: '/api/branches', baseUrl: '/api/branches',
        searchKeys: ['address', 'phone'], defaultSort: { key: 'address', dir: 'asc' },
        columns: [
            { key: 'address', title: 'Адрес', sortable: true },
            { key: 'openingHours', title: 'Часы работы' },
            { key: 'phone', title: 'Телефон' }
        ],
        fields: [
            { name: 'address', label: 'Адрес', required: true, maxlength: '255' },
            { name: 'openingHours', label: 'Часы работы', required: true, maxlength: '100' },
            { name: 'phone', label: 'Телефон', required: true, pattern: '^\\+?[0-9]{10,15}$', invalid: 'Телефон: 10–15 цифр' }
        ]
    });

    createCrud({
        container: document.getElementById('tFaq'), title: 'вопрос', labelKey: 'question', listUrl: '/api/faq', baseUrl: '/api/faq',
        searchKeys: ['question', 'answer'], defaultSort: { key: 'sortOrder', dir: 'asc' },
        columns: [
            { key: 'sortOrder', title: '№', sortable: true },
            { key: 'question', title: 'Вопрос', sortable: true },
            { key: 'answer', title: 'Ответ' }
        ],
        fields: [
            { name: 'question', label: 'Вопрос', required: true, maxlength: '300' },
            { name: 'answer', label: 'Ответ', type: 'textarea', required: true, maxlength: '2000' },
            { name: 'sortOrder', label: 'Порядок', type: 'number', min: '0', default: '0' }
        ],
        beforeSave: body => { body.sortOrder = body.sortOrder ?? 0; }
    });
})();
