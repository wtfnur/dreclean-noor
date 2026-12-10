/** Контакты: список филиалов и форма обратного звонка. */
'use strict';

(async () => {
    await initPage();
    try {
        const branches = await api('GET', '/api/branches');
        setChildren(document.getElementById('branches'), branches.map(b => el('div', { class: 'col-md-6' },
            el('div', { class: 'card h-100' }, el('div', { class: 'card-body' },
                el('h2', { class: 'h6', text: b.address }),
                el('div', { class: 'small', text: '🕘 ' + b.openingHours }),
                el('div', { class: 'small', text: '☎ ' + b.phone }))))));
    } catch (e) {
        showAlert('cbAlert', e.message);
    }
    const form = document.getElementById('callbackForm');
    if (hasRole('RECEPTIONIST', 'TECHNICIAN', 'ADMIN')) form.closest('.card').classList.add('d-none');
    form.addEventListener('submit', async e => {
        e.preventDefault();
        if (!validateForm(form)) return;
        try {
            await api('POST', '/api/callbacks', formData(form));
            form.reset();
            showAlert('cbAlert', 'Спасибо! Мы перезвоним вам в ближайшее время.', 'success');
        } catch (err) {
            showFieldErrors(form, err.fields);
            showAlert('cbAlert', err.message);
        }
    });
})();
