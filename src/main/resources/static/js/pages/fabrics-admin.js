/** Редактирование справочника тканей (мастер, админ). */
'use strict';

/** Описание CRUD для тканей (используется и в админке). */
function fabricsCrud(container) {
    return createCrud({
        container, title: 'ткань', listUrl: '/api/fabrics', baseUrl: '/api/fabrics',
        searchKeys: ['name', 'careRecommendations'], defaultSort: { key: 'name', dir: 'asc' },
        columns: [
            { key: 'name', title: 'Ткань', sortable: true },
            { key: 'careRecommendations', title: 'Рекомендации по уходу' }
        ],
        fields: [
            { name: 'name', label: 'Название', required: true, maxlength: '100' },
            { name: 'careRecommendations', label: 'Рекомендации по уходу', type: 'textarea', maxlength: '2000' }
        ]
    });
}

if (document.getElementById('crud')) {
    (async () => {
        if (!await initPage(['TECHNICIAN', 'ADMIN'])) return;
        fabricsCrud(document.getElementById('crud'));
    })();
}
