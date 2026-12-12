/**
 * Универсальный CRUD-модуль для справочников: таблица с поиском, сортировкой,
 * пагинацией, модальная форма добавления/редактирования и удаление с подтверждением.
 */
'use strict';

/**
 * Создаёт CRUD-раздел.
 * cfg: {container, listUrl, baseUrl, columns, fields, searchKeys, defaultSort, title, mapRow, readOnly, filters}
 */
function createCrud(cfg) {
    const alertBox = el('div');
    const searchInput = el('input', { type: 'search', class: 'form-control', placeholder: 'Поиск…', 'aria-label': 'Поиск', maxlength: '100' });
    const addBtn = el('button', { type: 'button', class: 'btn btn-dc', text: '+ Добавить' });
    const extraFilters = el('div', { class: 'd-flex gap-2' });
    const tableBox = el('div');
    const toolbar = el('div', { class: 'd-flex flex-wrap gap-2 mb-3' },
        el('div', { class: 'flex-grow-1' }, searchInput), extraFilters, cfg.readOnly ? null : addBtn);
    setChildren(cfg.container, alertBox, toolbar, tableBox);

    const columns = [...cfg.columns];
    if (!cfg.readOnly) {
        columns.push({
            key: '_actions', title: 'Действия', render: row => el('div', { class: 'btn-group btn-group-sm' },
                el('button', { type: 'button', class: 'btn btn-outline-primary', text: 'Изменить', onclick: () => openForm(row) }),
                el('button', { type: 'button', class: 'btn btn-outline-danger', text: 'Удалить', onclick: () => remove(row) }))
        });
    }
    const table = createLocalTable({
        container: tableBox, columns, searchKeys: cfg.searchKeys, defaultSort: cfg.defaultSort, filter: cfg.filter
    });
    searchInput.addEventListener('input', () => table.setQuery(searchInput.value.trim()));
    addBtn.addEventListener('click', () => openForm(null));
    (cfg.filters || []).forEach(f => extraFilters.append(f));

    /** Загружает список с сервера. */
    async function load() {
        try {
            const data = await api('GET', cfg.listUrl);
            const rows = Array.isArray(data) ? data : data.content;
            table.setRows(cfg.mapRow ? rows.map(cfg.mapRow) : rows);
        } catch (e) {
            showAlert(alertBox, e.message);
        }
    }

    /** Создаёт поле формы по описанию. */
    async function buildField(f, value) {
        const id = 'f_' + f.name;
        const common = { id, name: f.name, required: !!f.required, maxlength: f.maxlength, minlength: f.minlength, min: f.min, max: f.max, pattern: f.pattern, step: f.step };
        let input;
        if (f.type === 'textarea') {
            input = el('textarea', { ...common, class: 'form-control', rows: '4' });
            input.value = value ?? '';
        } else if (f.type === 'select') {
            const options = typeof f.options === 'function' ? await f.options() : f.options;
            input = el('select', { ...common, class: 'form-select' },
                f.required ? null : el('option', { value: '', text: '—' }),
                options.map(o => el('option', { value: String(o.value), text: o.text, selected: String(o.value) === String(value ?? '') })));
        } else if (f.type === 'checkbox') {
            input = el('input', { ...common, type: 'checkbox', class: 'form-check-input', required: false });
            input.checked = value === undefined || value === null ? !!f.default : !!value;
            return el('div', { class: 'form-check mb-3' }, input, el('label', { class: 'form-check-label', for: id, text: f.label }));
        } else {
            input = el('input', { ...common, type: f.type || 'text', class: 'form-control' });
            if (f.type !== 'password') input.value = value ?? (f.default ?? '');
        }
        return el('div', { class: 'mb-3' },
            el('label', { class: 'form-label', for: id, text: f.label + (f.required ? ' *' : '') }), input,
            f.hint ? el('div', { class: 'form-text', text: f.hint }) : null,
            el('div', { class: 'invalid-feedback', text: f.invalid || 'Проверьте значение поля' }));
    }

    /** Открывает модальную форму добавления или редактирования. */
    async function openForm(row) {
        const formAlert = el('div');
        const form = el('form', { novalidate: true });
        for (const f of cfg.fields) {
            if (row && f.createOnly) continue;
            const fieldCfg = row && f.editOverride ? { ...f, ...f.editOverride } : f;
            form.append(await buildField(fieldCfg, row ? row[f.name] : undefined));
        }
        const saveBtn = el('button', { type: 'submit', class: 'btn btn-dc', text: 'Сохранить' });
        const modalEl = el('div', { class: 'modal fade', tabindex: '-1' },
            el('div', { class: 'modal-dialog modal-lg modal-dialog-scrollable' },
                el('div', { class: 'modal-content' },
                    el('div', { class: 'modal-header' },
                        el('h5', { class: 'modal-title', text: (row ? 'Изменение: ' : 'Добавление: ') + cfg.title }),
                        el('button', { type: 'button', class: 'btn-close', 'data-bs-dismiss': 'modal', 'aria-label': 'Закрыть' })),
                    el('div', { class: 'modal-body' }, formAlert, form),
                    el('div', { class: 'modal-footer' },
                        el('button', { type: 'button', class: 'btn btn-secondary', 'data-bs-dismiss': 'modal', text: 'Отмена' }), saveBtn))));
        document.body.append(modalEl);
        const modal = new bootstrap.Modal(modalEl);
        modalEl.addEventListener('hidden.bs.modal', () => modalEl.remove());

        const submit = async e => {
            e.preventDefault();
            if (!validateForm(form)) return;
            const body = formData(form);
            if (cfg.beforeSave) cfg.beforeSave(body, row);
            try {
                if (row) await api('PUT', cfg.baseUrl + '/' + row.id, body);
                else await api('POST', cfg.baseUrl, body);
                modal.hide();
                showAlert(alertBox, 'Изменения сохранены', 'success');
                load();
            } catch (err) {
                showFieldErrors(form, err.fields);
                showAlert(formAlert, err.message);
            }
        };
        form.addEventListener('submit', submit);
        saveBtn.addEventListener('click', submit);
        modal.show();
    }

    /** Удаляет запись после подтверждения. */
    async function remove(row) {
        const ok = await confirmDialog('Удалить запись «' + (row[cfg.labelKey || 'name'] ?? row.id) + '»?');
        if (!ok) return;
        try {
            await api('DELETE', cfg.baseUrl + '/' + row.id);
            showAlert(alertBox, 'Запись удалена', 'success');
            load();
        } catch (e) {
            showAlert(alertBox, e.message);
        }
    }

    load();
    return { reload: load, table };
}
