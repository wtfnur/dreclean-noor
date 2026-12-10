/** Вход и регистрация. После входа — переход в раздел, соответствующий роли. */
'use strict';

/** Стартовая страница для роли. */
function homeForRole(role) {
    return { CLIENT: '/account/index.html', RECEPTIONIST: '/staff/inbox.html', TECHNICIAN: '/staff/queue.html', ADMIN: '/admin/stats.html' }[role] || '/';
}

/** Безопасный адрес перехода после входа (только внутренние пути). */
function nextUrl(role) {
    const next = param('next');
    return next && next.startsWith('/') && !next.startsWith('//') ? next : homeForRole(role);
}

(async () => {
    await initPage();
    const login = document.getElementById('loginForm');
    if (login) {
        login.addEventListener('submit', async e => {
            e.preventDefault();
            if (!validateForm(login)) return;
            try {
                const me = await api('POST', '/api/auth/login', formData(login));
                location.href = nextUrl(me.role);
            } catch (err) {
                showAlert('alert', err.message);
            }
        });
    }
    const reg = document.getElementById('registerForm');
    if (reg) {
        const p2 = document.getElementById('password2');
        const checkMatch = () => p2.setCustomValidity(p2.value === reg.password.value ? '' : 'mismatch');
        p2.addEventListener('input', checkMatch);
        reg.password.addEventListener('input', checkMatch);
        reg.addEventListener('submit', async e => {
            e.preventDefault();
            checkMatch();
            if (!validateForm(reg)) return;
            const body = formData(reg);
            try {
                await api('POST', '/api/auth/register', body);
                location.href = '/account/index.html';
            } catch (err) {
                showFieldErrors(reg, err.fields);
                showAlert('alert', err.message);
            }
        });
    }
})();
