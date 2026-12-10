/** Страница FAQ: аккордеон с вопросами и ответами. */
'use strict';

(async () => {
    await initPage();
    try {
        const items = await api('GET', '/api/faq');
        setChildren(document.getElementById('faqList'), items.map((f, i) => el('div', { class: 'accordion-item' },
            el('h2', { class: 'accordion-header' },
                el('button', { class: 'accordion-button' + (i ? ' collapsed' : ''), type: 'button', 'data-bs-toggle': 'collapse', 'data-bs-target': '#faq' + f.id, text: f.question })),
            el('div', { id: 'faq' + f.id, class: 'accordion-collapse collapse' + (i ? '' : ' show'), 'data-bs-parent': '#faqList' },
                el('div', { class: 'accordion-body', text: f.answer })))));
    } catch (e) {
        showAlert('alert', e.message);
    }
})();
