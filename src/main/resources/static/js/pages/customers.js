/** Картотека клиентов (приёмщик, админ). */
'use strict';

(async () => {
    if (!await initPage(['RECEPTIONIST', 'ADMIN'])) return;
    createCrud({
        container: document.getElementById('crud'), title: 'клиент', labelKey: 'fullName',
        listUrl: '/api/customers', baseUrl: '/api/customers',
        searchKeys: ['fullName', 'phone', 'email'], defaultSort: { key: 'fullName', dir: 'asc' },
        columns: [
            { key: 'fullName', title: 'ФИО', sortable: true },
            { key: 'phone', title: 'Телефон', sortable: true },
            { key: 'email', title: 'Email', sortable: true },
            { key: 'createdAt', title: 'Зарегистрирован', sortable: true, render: u => fmtDate(u.createdAt) },
            { key: '_o', title: 'Заказы', render: u => el('a', { href: '/staff/orders.html' + qs({ client: u.phone }), class: 'small', text: 'Заказы клиента' }) }
        ],
        fields: [
            { name: 'fullName', label: 'ФИО', required: true, maxlength: '150' },
            { name: 'phone', label: 'Телефон', required: true, pattern: '^\\+?[0-9]{10,15}$', invalid: 'Телефон: 10–15 цифр' },
            { name: 'email', label: 'Email', type: 'email', required: true, maxlength: '150', invalid: 'Введите корректный email' },
            { name: 'password', label: 'Пароль', type: 'password', required: true, minlength: '8', hint: 'Не менее 8 символов. Клиент сможет войти на сайт.', invalid: 'Не менее 8 символов',
              editOverride: { required: false, label: 'Новый пароль (пусто — не менять)' } }
        ]
    });
})();
