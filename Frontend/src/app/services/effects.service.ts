import { Injectable } from '@angular/core';

declare const AOS: {
  init: (options?: { duration?: number; once?: boolean; offset?: number }) => void;
  refresh: () => void;
  refreshHard?: () => void;
};

@Injectable({ providedIn: 'root' })
export class EffectsService {
  private aosInitialized = false;

  launchConfetti(): void {
    const colors = ['#E0161A', '#F48A0A', '#FFA63A', '#B80F0F'];
    for (let i = 0; i < 60; i++) {
      const dot = document.createElement('div');
      dot.className = 'conf';
      dot.style.left = Math.random() * 100 + 'vw';
      dot.style.background = colors[i % 4];
      dot.style.animationDelay = Math.random() * 0.6 + 's';
      document.body.appendChild(dot);
      setTimeout(() => dot.remove(), 2600);
    }
  }

  initOrRefreshAos(duration = 700, offset = 55): void {
    if (typeof AOS === 'undefined') return;
    if (!this.aosInitialized) {
      AOS.init({ duration, once: true, offset });
      this.aosInitialized = true;
    } else {
      setTimeout(() => {
        if (typeof AOS.refreshHard === 'function') {
          AOS.refreshHard();
        } else {
          AOS.refresh();
        }
      }, 60);
    }
  }
}
