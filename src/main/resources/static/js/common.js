/**
 * Общие функции фронтенда: запросы к API с CSRF, шапка и подвал по роли,
 * безопасное создание элементов (только textContent), форматирование,
 * таблицы с сортировкой и пагинацией.
 */
'use strict';

/** Названия статусов заказа по-русски. */
const STATUS_LABELS = {
    REQUESTED: 'Заявка', ACCEPTED: 'Принят', IN_PROGRESS: 'В работе', READY: 'Готов',
    DELIVERED: 'Выдан', CANCELLED: 'Отменён', DAMAGED: 'Повреждение'
};

/** Цвета бейджей статусов. */
const STATUS_COLORS = {
    REQUESTED: 'secondary', ACCEPTED: 'info', IN_PROGRESS: 'primary', READY: 'success',
    DELIVERED: 'dark', CANCELLED: 'light', DAMAGED: 'danger'
};

/** Названия ролей по-русски. */
const ROLE_LABELS = {
    CLIENT: 'Клиент', RECEPTIONIST: 'Приёмщик', TECHNICIAN: 'Мастер-технолог', ADMIN: 'Администратор'
};

/** Текущий пользователь (null — гость). */
let currentUser = null;

/** Читает значение cookie по имени. */
function getCookie(name) {
    const m = document.cookie.match('(?:^|; )' + name.replace(/[.$?*|{}()[\]\\/+^]/g, '\\$&') + '=([^;]*)');
    return m ? decodeURIComponent(m[1]) : null;
}

/** Ошибка API с HTTP-кодом и ошибками полей. */
class ApiError extends Error {
    constructor(status, message, fields) {
        super(message);
        this.status = status;
        this.fields = fields || {};
    }
}

/**
 * Выполняет запрос к REST API. Для изменяющих запросов добавляет CSRF-токен.
 * Возвращает разобранный JSON или null; при ошибке бросает ApiError.
 */
async function api(method, url, body) {
    const opts = { method, credentials: 'same-origin', headers: { 'Accept': 'application/json' } };
    if (method !== 'GET') {
        const token = getCookie('XSRF-TOKEN');
        if (token) opts.headers['X-XSRF-TOKEN'] = token;
    }
    if (body !== undefined) {
        opts.headers['Content-Type'] = 'application/json';
        opts.body = JSON.stringify(body);
    }
    let res;
    try {
        res = await fetch(url, opts);
    } catch (e) {
        throw new ApiError(0, 'Сервер недоступен. Проверьте подключение.');
    }
    if (res.status === 204) return null;
    const text = await res.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch (e) { data = null; }
    if (!res.ok) {
        const msg = (data && data.message) || ('Ошибка ' + res.status);
        throw new ApiError(res.status, msg, data && data.fields);
    }
    return data;
}

/** Строит query-строку, пропуская пустые значения; массивы — повторяющимися параметрами. */
function qs(params) {
    const p = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => {
        if (v === null || v === undefined || v === '') return;
        if (Array.isArray(v)) v.forEach(x => p.append(k, x)); else p.append(k, v);
    });
    const s = p.toString();
    return s ? '?' + s : '';
}

/**
 * Создаёт DOM-элемент. Текст вставляется только через textContent (защита от XSS).
 * attrs: class, text, обработчики on* и обычные атрибуты.
 */
function el(tag, attrs, ...children) {
    const e = document.createElement(tag);
    Object.entries(attrs || {}).forEach(([k, v]) => {
        if (v === null || v === undefined || v === false) return;
        if (k === 'class') e.className = v;
        else if (k === 'text') e.textContent = v;
        else if (k.startsWith('on') && typeof v === 'function') e.addEventListener(k.substring(2), v);
        else if (k === 'value') e.value = v;
        else if (v === true) e.setAttribute(k, '');
        else e.setAttribute(k, v);
    });
    children.flat().forEach(c => {
        if (c === null || c === undefined || c === false) return;
        e.append(c instanceof Node ? c : document.createTextNode(String(c)));
    });
    return e;
}

/** Очищает элемент и вставляет в него детей. */
function setChildren(target, ...children) {
    target.replaceChildren(...children.flat().filter(c => c !== null && c !== undefined));
}

/** Форматирует сумму в рублях. */
function money(v) {
    if (v === null || v === undefined) return '—';
    return Number(v).toLocaleString('ru-RU', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + ' ₽';
}

/** Форматирует дату (YYYY-MM-DD или ISO) как ДД.ММ.ГГГГ. */
function fmtDate(v) {
    if (!v) return '—';
    const d = new Date(v.length === 10 ? v + 'T00:00:00' : v);
    return d.toLocaleDateString('ru-RU');
}

/** Форматирует дату и время. */
function fmtDateTime(v) {
    if (!v) return '—';
    return new Date(v).toLocaleString('ru-RU', { dateStyle: 'short', timeStyle: 'short' });
}

/** Бейдж статуса заказа. */
function statusBadge(status) {
    const color = STATUS_COLORS[status] || 'secondary';
    const textClass = color === 'light' ? ' text-dark border' : '';
    return el('span', { class: 'badge bg-' + color + textClass, text: STATUS_LABELS[status] || status });
}

/** Показывает сообщение (alert) в контейнере. */
function showAlert(container, message, type = 'danger') {
    if (typeof container === 'string') container = document.getElementById(container);
    if (!container) return;
    const close = el('button', { type: 'button', class: 'btn-close', 'data-bs-dismiss': 'alert', 'aria-label': 'Закрыть' });
    setChildren(container, el('div', { class: 'alert alert-' + type + ' alert-dismissible fade show', role: 'alert' },
        el('span', { text: message }), close));
}

/** Очищает контейнер сообщений. */
function clearAlert(container) {
    if (typeof container === 'string') container = document.getElementById(container);
    if (container) container.replaceChildren();
}

/** Подсвечивает поля формы с ошибками валидации (по атрибуту name). */
function showFieldErrors(form, fields) {
    form.querySelectorAll('.is-invalid').forEach(x => x.classList.remove('is-invalid'));
    form.querySelectorAll('.invalid-feedback.dynamic').forEach(x => x.remove());
    Object.entries(fields || {}).forEach(([name, msg]) => {
        const input = form.querySelector('[name="' + name + '"]');
        if (!input) return;
        input.classList.add('is-invalid');
        input.after(el('div', { class: 'invalid-feedback dynamic', text: msg }));
    });
}

/** Собирает значения формы в объект (checkbox → boolean, number → число). */
function formData(form) {
    const obj = {};
    form.querySelectorAll('input[name], select[name], textarea[name]').forEach(i => {
        if (i.type === 'checkbox') obj[i.name] = i.checked;
        else if (i.type === 'number') obj[i.name] = i.value === '' ? null : Number(i.value);
        else obj[i.name] = i.value.trim() === '' ? null : i.value.trim();
    });
    return obj;
}

/** Проверка формы средствами браузера (те же правила повторяются на сервере). */
function validateForm(form) {
    if (!form.checkValidity()) {
        form.classList.add('was-validated');
        return false;
    }
    form.classList.remove('was-validated');
    return true;
}

/** Загружает текущего пользователя. */
async function loadMe() {
    try {
        currentUser = await api('GET', '/api/auth/me');
    } catch (e) {
        currentUser = null;
    }
    return currentUser;
}

/** Есть ли у текущего пользователя одна из ролей. */
function hasRole(...roles) {
    return !!currentUser && roles.includes(currentUser.role);
}

/** Пункты меню по ролям. */
function navItems() {
    const items = [
        { href: '/catalog.html', text: currentUser && currentUser.role !== 'CLIENT' ? 'Услуги' : 'Услуги и цены' },
        { href: '/calculator.html', text: 'Калькулятор', hide: hasRole('TECHNICIAN') },
        { href: '/track.html', text: currentUser && currentUser.role !== 'CLIENT' ? 'Отследить' : 'Отследить заказ' },
        { text: 'Справка', children: [
            { href: '/fabrics.html', text: 'Уход за тканями' },
            { href: '/faq.html', text: 'Вопросы и ответы' },
            { href: '/reviews.html', text: 'Отзывы' },
            { href: '/contacts.html', text: 'Контакты' },
            { href: '/about.html', text: 'Об авторе' }
        ] }
    ];
    if (hasRole('CLIENT')) {
        items.push({ href: '/account/index.html', text: 'Личный кабинет' });
    }
    if (hasRole('RECEPTIONIST', 'ADMIN')) {
        items.push({ text: 'Приёмка', children: [
            { href: '/staff/inbox.html', text: 'Входящие заявки' },
            { href: '/staff/orders.html', text: 'Заказы' },
            { href: '/staff/order.html', text: 'Новый заказ' },
            { href: '/staff/customers.html', text: 'Клиенты' },
            { href: '/staff/queue.html', text: 'Очередь работ (просмотр)', hide: hasRole('ADMIN') }
        ].filter(c => !c.hide) });
    }
    if (hasRole('TECHNICIAN', 'ADMIN')) {
        items.push({ text: 'Мастерская', children: [
            { href: '/staff/queue.html', text: 'Очередь работ' },
            { href: '/staff/fabrics.html', text: 'Справочник тканей' }
        ] });
    }
    if (hasRole('ADMIN')) {
        items.push({ text: 'Админка', children: [
            { href: '/admin/stats.html', text: 'Статистика' },
            { href: '/admin/users.html', text: 'Пользователи' },
            { href: '/admin/reference.html', text: 'Справочники' },
            { href: '/admin/reviews.html', text: 'Модерация отзывов' }
        ] });
    }
    return items.filter(i => !i.hide);
}

/** Рисует шапку с навигацией в зависимости от роли. */
function renderHeader() {
    const header = document.getElementById('app-header');
    if (!header) return;
    const path = location.pathname;
    const ul = el('ul', { class: 'navbar-nav me-auto mb-2 mb-lg-0' });
    navItems().forEach((item, idx) => {
        if (item.children) {
            const id = 'dd' + idx;
            const active = item.children.some(c => c.href === path);
            const menu = el('ul', { class: 'dropdown-menu', 'aria-labelledby': id },
                item.children.map(c => el('li', {}, el('a', { class: 'dropdown-item' + (c.href === path ? ' active' : ''), href: c.href, text: c.text }))));
            ul.append(el('li', { class: 'nav-item dropdown' },
                el('a', { class: 'nav-link dropdown-toggle' + (active ? ' active' : ''), href: '#', id, role: 'button', 'data-bs-toggle': 'dropdown', 'aria-expanded': 'false', text: item.text }),
                menu));
        } else {
            ul.append(el('li', { class: 'nav-item' },
                el('a', { class: 'nav-link' + (item.href === path ? ' active' : ''), href: item.href, text: item.text })));
        }
    });

    const right = el('div', { class: 'd-flex align-items-center gap-2' });
    if (currentUser) {
        right.append(el('span', { class: 'text-white small me-2' },
            el('span', { class: 'd-none d-xxl-inline', text: currentUser.fullName + ' ' }),
            el('span', { class: 'badge bg-light text-dark', title: currentUser.fullName, text: ROLE_LABELS[currentUser.role] })));
        right.append(el('button', { class: 'btn btn-outline-light btn-sm', type: 'button', text: 'Выйти', onclick: logout }));
    } else {
        right.append(el('a', { class: 'btn btn-outline-light btn-sm', href: '/login.html', text: 'Войти' }));
        right.append(el('a', { class: 'btn btn-light btn-sm', href: '/register.html', text: 'Регистрация' }));
    }

    setChildren(header, el('nav', { class: 'navbar navbar-expand-lg navbar-dark navbar-dc' },
        el('div', { class: 'container' },
            el('a', { class: 'navbar-brand fw-bold', href: '/' }, '🧺 ЧистоДом'),
            el('button', { class: 'navbar-toggler', type: 'button', 'data-bs-toggle': 'collapse', 'data-bs-target': '#mainNav', 'aria-controls': 'mainNav', 'aria-expanded': 'false', 'aria-label': 'Меню' },
                el('span', { class: 'navbar-toggler-icon' })),
            el('div', { class: 'collapse navbar-collapse', id: 'mainNav' }, ul, right))));
}

/** Рисует подвал с контактами и ссылкой «Об авторе». */
function renderFooter() {
    const footer = document.getElementById('app-footer');
    if (!footer) return;
    setChildren(footer, el('div', { class: 'footer-dc mt-5 py-4' },
        el('div', { class: 'container' },
            el('div', { class: 'row gy-3' },
                el('div', { class: 'col-md-4' },
                    el('div', { class: 'fw-bold text-white', text: 'Химчистка «ЧистоДом»' }),
                    el('div', { class: 'small', text: 'Информационно-справочная система химчистки' })),
                el('div', { class: 'col-md-4 small' },
                    el('div', { text: 'Телефон: +7 (495) 000-00-01' }),
                    el('div', { text: 'Ежедневно с 9:00 до 21:00' }),
                    el('a', { href: '/contacts.html', text: 'Все филиалы и контакты' })),
                el('div', { class: 'col-md-4 small text-md-end' },
                    el('a', { href: '/about.html', text: 'Об авторе' }), el('br'),
                    el('span', { text: '© ' + new Date().getFullYear() + ' Курсовой проект' }))))));
}

/** Выход из системы. */
async function logout() {
    try { await api('POST', '/api/auth/logout'); } catch (e) { /* игнорируем */ }
    location.href = '/';
}

/**
 * Инициализация страницы: загружает пользователя, рисует шапку и подвал.
 * Если указаны роли — гость отправляется на вход, чужая роль — на страницу 403.
 */
async function initPage(roles) {
    await loadMe();
    renderHeader();
    renderFooter();
    if (roles && roles.length) {
        if (!currentUser) {
            location.href = '/login.html?next=' + encodeURIComponent(location.pathname + location.search);
            return false;
        }
        if (!roles.includes(currentUser.role)) {
            location.href = '/403.html';
            return false;
        }
    }
    return true;
}

/** Окно подтверждения на Bootstrap (без браузерного confirm). */
function confirmDialog(message, okText = 'Удалить') {
    return new Promise(resolve => {
        const okBtn = el('button', { type: 'button', class: 'btn btn-danger', text: okText });
        const modalEl = el('div', { class: 'modal fade', tabindex: '-1' },
            el('div', { class: 'modal-dialog modal-dialog-centered' },
                el('div', { class: 'modal-content' },
                    el('div', { class: 'modal-header' }, el('h5', { class: 'modal-title', text: 'Подтверждение' }),
                        el('button', { type: 'button', class: 'btn-close', 'data-bs-dismiss': 'modal' })),
                    el('div', { class: 'modal-body' }, el('p', { class: 'mb-0', text: message })),
                    el('div', { class: 'modal-footer' },
                        el('button', { type: 'button', class: 'btn btn-secondary', 'data-bs-dismiss': 'modal', text: 'Отмена' }), okBtn))));
        document.body.append(modalEl);
        const modal = new bootstrap.Modal(modalEl);
        let result = false;
        okBtn.addEventListener('click', () => { result = true; modal.hide(); });
        modalEl.addEventListener('hidden.bs.modal', () => { modalEl.remove(); resolve(result); });
        modal.show();
    });
}

/**
 * Рисует таблицу. columns: [{key, title, sortable, render(row)}].
 * sortState: {key, dir}; onSort(key) вызывается при клике по заголовку.
 */
function renderTable(container, columns, rows, sortState, onSort, emptyText = 'Нет данных') {
    const thead = el('thead', { class: 'table-light' }, el('tr', {}, columns.map(c => {
        const th = el('th', { class: c.sortable ? 'sortable' : '', scope: 'col', text: c.title });
        if (c.sortable) {
            if (sortState && sortState.key === c.key) th.append(el('span', { class: 'sort-ind', text: sortState.dir === 'desc' ? '▼' : '▲' }));
            th.addEventListener('click', () => onSort(c.key));
        }
        return th;
    })));
    const tbody = el('tbody');
    if (!rows.length) {
        tbody.append(el('tr', {}, el('td', { colspan: columns.length, class: 'text-center text-muted py-4', text: emptyText })));
    }
    rows.forEach(r => tbody.append(el('tr', {}, columns.map(c => {
        const v = c.render ? c.render(r) : r[c.key];
        return el('td', {}, v === null || v === undefined || v === '' ? '—' : v);
    }))));
    setChildren(container, el('div', { class: 'table-responsive' }, el('table', { class: 'table table-hover table-sm align-middle bg-white' }, thead, tbody)));
}

/** Рисует пагинацию и выбор размера страницы (10/20/50). */
function renderPager(container, page, totalPages, totalElements, size, onPage, onSize) {
    const ul = el('ul', { class: 'pagination pagination-sm mb-0' });
    const add = (label, p, disabled, active) => ul.append(el('li', { class: 'page-item' + (disabled ? ' disabled' : '') + (active ? ' active' : '') },
        el('a', { class: 'page-link', href: '#', text: label, onclick: e => { e.preventDefault(); if (!disabled) onPage(p); } })));
    add('«', page - 1, page <= 0, false);
    const start = Math.max(0, page - 3), end = Math.min(totalPages, start + 7);
    for (let i = start; i < end; i++) add(String(i + 1), i, false, i === page);
    add('»', page + 1, page >= totalPages - 1, false);
    const sel = el('select', { class: 'form-select form-select-sm w-auto', 'aria-label': 'Строк на странице', onchange: e => onSize(Number(e.target.value)) },
        [10, 20, 50].map(n => el('option', { value: String(n), selected: n === size, text: n + ' строк' })));
    setChildren(container, el('div', { class: 'd-flex flex-wrap align-items-center gap-3' },
        ul, sel, el('span', { class: 'text-muted small', text: 'Всего записей: ' + totalElements })));
}

/**
 * Клиентская таблица: поиск, сортировка, пагинация по уже загруженному списку.
 * Возвращает объект с методом setRows(rows).
 */
function createLocalTable(opts) {
    const state = { rows: [], sort: opts.defaultSort || null, page: 0, size: 10, q: '' };
    const tableBox = el('div');
    const pagerBox = el('div', { class: 'mt-2' });
    opts.container.replaceChildren(tableBox, pagerBox);

    function draw() {
        let rows = state.rows;
        if (state.q && opts.searchKeys) {
            const q = state.q.toLowerCase();
            rows = rows.filter(r => opts.searchKeys.some(k => String(r[k] ?? '').toLowerCase().includes(q)));
        }
        if (opts.filter) rows = rows.filter(opts.filter);
        if (state.sort) {
            const { key, dir } = state.sort;
            rows = [...rows].sort((a, b) => {
                const x = a[key], y = b[key];
                const cmp = typeof x === 'number' && typeof y === 'number' ? x - y : String(x ?? '').localeCompare(String(y ?? ''), 'ru');
                return dir === 'desc' ? -cmp : cmp;
            });
        }
        const totalPages = Math.max(1, Math.ceil(rows.length / state.size));
        if (state.page >= totalPages) state.page = totalPages - 1;
        const pageRows = rows.slice(state.page * state.size, (state.page + 1) * state.size);
        renderTable(tableBox, opts.columns, pageRows, state.sort, key => {
            state.sort = { key, dir: state.sort && state.sort.key === key && state.sort.dir === 'asc' ? 'desc' : 'asc' };
            draw();
        });
        renderPager(pagerBox, state.page, totalPages, rows.length, state.size,
            p => { state.page = p; draw(); }, s => { state.size = s; state.page = 0; draw(); });
    }

    return {
        setRows(rows) { state.rows = rows; draw(); },
        setQuery(q) { state.q = q; state.page = 0; draw(); },
        redraw: draw
    };
}

/** Параметр из адресной строки. */
function param(name) {
    return new URLSearchParams(location.search).get(name);
}

/** Сегодняшняя дата в формате YYYY-MM-DD. */
function todayIso() {
    const d = new Date();
    return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().substring(0, 10);
}
