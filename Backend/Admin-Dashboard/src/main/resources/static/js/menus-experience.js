/* YallaFood — Menus & plats : animations et finitions visuelles.
   Aucune logique métier : ce script ne modifie ni les formulaires, ni les URLs, ni les données. */
document.addEventListener('DOMContentLoaded', () => {
    const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    const $ = (sel, root = document) => root.querySelector(sel);
    const $$ = (sel, root = document) => Array.from(root.querySelectorAll(sel));
    const fmt = new Intl.NumberFormat('fr-FR');

    /* ---------- Aperçu local des images de plats ---------- */
    $$('input[type="file"][name="image"]').forEach((input) => {
        const preview = $('[data-image-preview]', input.closest('label'));
        if (!preview) return;

        input.addEventListener('change', () => {
            if (preview.dataset.objectUrl) URL.revokeObjectURL(preview.dataset.objectUrl);
            const file = input.files?.[0];
            if (!file || !file.type.startsWith('image/')) {
                preview.hidden = true;
                preview.removeAttribute('src');
                delete preview.dataset.objectUrl;
                return;
            }

            const objectUrl = URL.createObjectURL(file);
            preview.dataset.objectUrl = objectUrl;
            preview.src = objectUrl;
            preview.hidden = false;
        });
    });

    /* ---------- 1. Barre de progression du scroll ---------- */
    const bar = $('.scroll-progress');
    if (bar && !reduced) {
        let ticking = false;
        const update = () => {
            const max = document.documentElement.scrollHeight - window.innerHeight;
            bar.style.setProperty('--scroll', max > 0 ? Math.min(window.scrollY / max, 1) : 0);
            ticking = false;
        };
        window.addEventListener('scroll', () => { if (!ticking) { ticking = true; requestAnimationFrame(update); } }, { passive: true });
        update();
    }

    /* ---------- 2. Compteurs du hero (lus depuis le DOM) ---------- */
    const cards = $$('.menu-card');
    const categories = $$('.category-card');
    const plats = $$('.dish-table tbody tr');
    const dispo = plats.filter((row) => $('.menu-status.status-active', row)).length;
    const ratio = plats.length ? dispo / plats.length : 0;
    const targets = { menus: cards.length, categories: categories.length, plats: plats.length, dispo: Math.round(ratio * 100) };

    const countUp = (el, target) => {
        if (reduced || target === 0) { el.textContent = fmt.format(target); return; }
        const t0 = performance.now(), dur = 1400;
        const tick = (now) => {
            const p = Math.min((now - t0) / dur, 1);
            el.textContent = fmt.format(Math.round(target * (1 - Math.pow(1 - p, 4))));
            if (p < 1) requestAnimationFrame(tick);
        };
        requestAnimationFrame(tick);
    };
    const heroStats = $('.hero-stats');
    if (heroStats) {
        const run = () => {
            $$('[data-stat]', heroStats).forEach((el) => countUp(el, targets[el.dataset.stat] ?? 0));
            $('[data-stat-ring]', heroStats)?.style.setProperty('--ring', ratio);
        };
        if ('IntersectionObserver' in window && !reduced) {
            const io = new IntersectionObserver((entries, o) => {
                if (entries.some((e) => e.isIntersecting)) { run(); o.disconnect(); }
            }, { threshold: 0.3 });
            io.observe(heroStats);
        } else { run(); }
    }

    /* ---------- 3. Parallaxe + halo du hero ---------- */
    const hero = $('.menu-hero');
    if (hero && !reduced && window.matchMedia('(hover: hover)').matches) {
        const floaters = $$('.hero-floaters span', hero);
        hero.addEventListener('pointermove', (e) => {
            const r = hero.getBoundingClientRect();
            const nx = (e.clientX - r.left) / r.width - 0.5;
            const ny = (e.clientY - r.top) / r.height - 0.5;
            hero.style.setProperty('--gx', `${(nx + 0.5) * 100}%`);
            hero.style.setProperty('--gy', `${(ny + 0.5) * 100}%`);
            floaters.forEach((f) => {
                const depth = Number(f.dataset.depth) || 12;
                f.style.setProperty('--px', `${-nx * depth}px`);
                f.style.setProperty('--py', `${-ny * depth}px`);
            });
        });
        hero.addEventListener('pointerleave', () => floaters.forEach((f) => { f.style.setProperty('--px', '0px'); f.style.setProperty('--py', '0px'); }));
    }

    /* ---------- 4. Statut des menus -> liseré coloré ---------- */
    cards.forEach((card) => {
        const status = $('.menu-card-heading .menu-status', card)?.textContent.trim();
        if (status) card.dataset.status = status;
    });

    /* ---------- 5. Jauge de disponibilité par catégorie ---------- */
    categories.forEach((cat) => {
        const rows = $$('.dish-table tbody tr', cat);
        if (!rows.length) return;
        const ok = rows.filter((r) => $('.menu-status.status-active', r)).length;
        const meter = document.createElement('div');
        meter.className = 'cat-meter';
        meter.innerHTML = `<span>${ok}/${rows.length} disponible${ok > 1 ? 's' : ''}</span><i style="--fill:0"></i>`;
        $('.category-heading', cat)?.after(meter);
        const fill = ok / rows.length;
        meter.dataset.fill = fill;
        if (reduced) $('i', meter).style.setProperty('--fill', fill);
    });

    /* ---------- 6. Apparition en cascade au scroll ---------- */
    const revealTargets = [
        ...cards.map((el) => ({ el, cls: 'reveal' })),
        ...categories.map((el) => ({ el, cls: 'reveal' })),
        ...$$('.dish-table tbody tr').map((el) => ({ el, cls: 'row-reveal' })),
        ...$$('.empty-menu-state').map((el) => ({ el, cls: 'reveal' }))
    ];
    const showMeter = (el) => $$('.cat-meter', el).forEach((m) => $('i', m).style.setProperty('--fill', m.dataset.fill));
    if (reduced || !('IntersectionObserver' in window)) {
        $$('.cat-meter').forEach((m) => $('i', m).style.setProperty('--fill', m.dataset.fill));
        cards.forEach((c) => c.classList.add('is-in'));
    } else {
        revealTargets.forEach(({ el, cls }) => el.classList.add(cls));
        const io = new IntersectionObserver((entries) => {
            let i = 0;
            entries.filter((e) => e.isIntersecting).forEach((entry) => {
                const el = entry.target;
                el.style.setProperty('--delay', `${Math.min(i++, 6) * 0.07}s`);
                el.classList.add('is-in');
                showMeter(el);
                io.unobserve(el);
            });
        }, { threshold: 0.12, rootMargin: '0px 0px -40px 0px' });
        revealTargets.forEach(({ el }) => io.observe(el));
    }

    /* ---------- 7. Projecteur qui suit la souris sur les cartes ---------- */
    if (!reduced) {
        cards.forEach((card) => card.addEventListener('pointermove', (e) => {
            const r = card.getBoundingClientRect();
            card.style.setProperty('--mx', `${e.clientX - r.left}px`);
            card.style.setProperty('--my', `${e.clientY - r.top}px`);
        }));
    }

    /* ---------- 8. <details> : ouverture / fermeture fluides ---------- */
    $$('details.inline-editor, details.add-dish').forEach((details) => {
        const summary = $('summary', details);
        const body = $('.inline-form', details);
        if (!summary || !body || reduced || !body.animate) return;
        let anim = null;
        summary.addEventListener('click', (e) => {
            e.preventDefault();                       // on garde l'état natif open/close, piloté ici
            if (anim) anim.cancel();
            if (!details.open) {
                details.open = true;
                const h = body.offsetHeight;
                anim = body.animate({ height: ['0px', `${h}px`], opacity: [0, 1] }, { duration: 380, easing: 'cubic-bezier(.22,1,.36,1)' });
                body.style.overflow = 'hidden';
                anim.onfinish = anim.oncancel = () => { body.style.overflow = ''; anim = null; };
            } else {
                const h = body.offsetHeight;
                body.style.overflow = 'hidden';
                anim = body.animate({ height: [`${h}px`, '0px'], opacity: [1, 0] }, { duration: 280, easing: 'ease-in' });
                anim.onfinish = () => { details.open = false; body.style.overflow = ''; anim = null; };
                anim.oncancel = () => { body.style.overflow = ''; anim = null; };
            }
        });
    });

    /* ---------- 9. Ondulation sur les boutons ---------- */
    if (!reduced) {
        document.addEventListener('pointerdown', (e) => {
            const btn = e.target.closest('.primary-button, .action-button');
            if (!btn || btn.disabled) return;
            const r = btn.getBoundingClientRect();
            const dot = document.createElement('span');
            dot.className = 'ripple';
            dot.style.left = `${e.clientX - r.left}px`;
            dot.style.top = `${e.clientY - r.top}px`;
            btn.appendChild(dot);
            dot.addEventListener('animationend', () => dot.remove());
        });
    }

    /* ---------- 10. Bouton « chargement » à l'envoi (sans bloquer l'envoi) ---------- */
    document.addEventListener('submit', (e) => {
        const form = e.target;
        setTimeout(() => {
            if (e.defaultPrevented) return;           // confirm() annulé : on ne fait rien
            const btn = $('button[type="submit"]', form);
            if (btn) btn.classList.add('is-loading');
        }, 0);
    });

    /* ---------- 11. Les alertes de succès disparaissent en douceur ---------- */
    $$('.success-alert').forEach((alert) => {
        if (reduced) return;
        setTimeout(() => {
            alert.style.maxHeight = `${alert.offsetHeight}px`;
            requestAnimationFrame(() => alert.classList.add('is-leaving'));
            setTimeout(() => alert.remove(), 520);
        }, 6000);
    });
});