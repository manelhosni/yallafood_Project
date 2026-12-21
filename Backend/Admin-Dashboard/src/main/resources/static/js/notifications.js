document.addEventListener('DOMContentLoaded', () => {
    const searchInput = document.querySelector('[data-notification-search]');
    const filterButtons = [...document.querySelectorAll('[data-notification-filter]')];
    const cards = [...document.querySelectorAll('[data-notification-card]')];
    const emptyMessage = document.querySelector('[data-notification-filter-empty]');
    let activeFilter = 'all';

    const applyFilters = () => {
        const search = (searchInput?.value || '').trim().toLocaleLowerCase('fr');
        let visibleCount = 0;

        cards.forEach((card) => {
            const read = card.dataset.read === 'true';
            const matchesFilter = activeFilter === 'all'
                || (activeFilter === 'read' && read)
                || (activeFilter === 'unread' && !read);
            const matchesSearch = (card.dataset.search || '').toLocaleLowerCase('fr').includes(search);
            const visible = matchesFilter && matchesSearch;
            card.hidden = !visible;
            if (visible) visibleCount += 1;
        });

        if (emptyMessage) emptyMessage.hidden = visibleCount > 0;
    };

    filterButtons.forEach((button) => {
        button.addEventListener('click', () => {
            activeFilter = button.dataset.notificationFilter || 'all';
            filterButtons.forEach((candidate) => {
                const active = candidate === button;
                candidate.classList.toggle('active', active);
                candidate.setAttribute('aria-pressed', String(active));
            });
            applyFilters();
        });
    });

    searchInput?.addEventListener('input', applyFilters);
});
