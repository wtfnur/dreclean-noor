/** Управление пользователями и ролями (админ). */
'use strict';

(async () => {
    if (!await initPage(['ADMIN'])) return;
    const roleFilter = el('select', { class: 'form-select', 'aria-label': 'Фильтр по роли' },
        el('option', { value: '', text: 'Все роли' }),
        Object.entries(ROLE_LABELS).map(([k, v]) => el('option', { value: k, text: v })));
    const roleOptions = Object.entries(ROLE_LABELS).map(([k, v]) => ({ value: k, text: v }));
    const crud = createCrud({
        container: document.getElementById('crud'), title: 'пользователь', labelKey: 'fullName',
        listUrl: '/api/users', baseUrl: '/api/users',
        searchKeys: ['fullName', 'phone', 'email'], defaultSort: { key: 'fullName', dir: 'asc' },
        filters: [roleFilter],
        filter: u => !roleFilter.value || u.role === roleFilter.value,
        columns: [
            { key: 'fullName', title: 'ФИО', sortable: true },
            { key: 'phone', title: 'Телефон', sortable: true },
            { key: 'email', title: 'Email', sortable: true },
            { key: 'role', title: 'Роль', sortable: true, render: u => ROLE_LABELS[u.role] },
            { key: 'enabled', title: 'Активен', render: u => u.enabled ? '✔' : el('span', { class: 'text-danger', text: 'заблокирован' }) },
            { key: 'createdAt', title: 'Создан', sortable: true, render: u => fmtDate(u.createdAt) }
        ],
        fields: [
            { name: 'fullName', label: 'ФИО', required: true, maxlength: '150' },
            { name: 'phone', label: 'Телефон', required: true, pattern: '^\\+?[0-9]{10,15}$', invalid: 'Телефон: 10–15 цифр' },
            { name: 'email', label: 'Email', type: 'email', required: true, maxlength: '150', invalid: 'Введите корректный email' },
            { name: 'role', label: 'Роль', type: 'select', required: true, options: roleOptions },
            { name: 'enabled', label: 'Учётная запись активна', type: 'checkbox', default: true },
            { name: 'password', label: 'Пароль', type: 'password', required: true, minlength: '8', invalid: 'Не менее 8 символов',
              editOverride: { required: false, label: 'Новый пароль (пусто — не менять)' } }
        ]
    });
    roleFilter.addEventListener('change', () => crud.table.redraw());
})();
