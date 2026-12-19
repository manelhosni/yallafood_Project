document.addEventListener('DOMContentLoaded', () => {
    const counters = document.querySelectorAll('[data-count-up]');
    const chart = document.querySelector('.revenue-panel .chart');
    const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    const finishCounter = (counter) => {
        const target = Number(counter.dataset.countUp);
        if (!Number.isFinite(target)) return;

        if (reducedMotion) {
            counter.textContent = new Intl.NumberFormat('fr-FR').format(target);
            return;
        }

        const duration = 1300;
        const startedAt = performance.now();
        const animate = (now) => {
            const progress = Math.min((now - startedAt) / duration, 1);
            const easedProgress = 1 - Math.pow(1 - progress, 4);
            counter.textContent = new Intl.NumberFormat('fr-FR').format(
                Math.round(target * easedProgress)
            );
            if (progress < 1) requestAnimationFrame(animate);
        };
        requestAnimationFrame(animate);
    };

    if (reducedMotion || !('IntersectionObserver' in window)) {
        counters.forEach(finishCounter);
        chart?.closest('.revenue-panel')?.classList.add('is-visible');
        return;
    }

    const observer = new IntersectionObserver((entries, currentObserver) => {
        entries.forEach((entry) => {
            if (!entry.isIntersecting) return;
            if (entry.target.matches('[data-count-up]')) finishCounter(entry.target);
            if (entry.target === chart) chart.closest('.revenue-panel')?.classList.add('is-visible');
            currentObserver.unobserve(entry.target);
        });
    }, { threshold: 0.35 });

    counters.forEach((counter) => observer.observe(counter));
    if (chart) observer.observe(chart);
});
