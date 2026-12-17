import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { EffectsService } from '../../services/effects.service';
import { OrderService } from '../../services/order.service';

@Component({
  selector: 'app-tracking',
  templateUrl: './tracking.html',
})
export class TrackingComponent implements OnInit, OnDestroy {
  readonly orderService = inject(OrderService);
  private readonly effects = inject(EffectsService);

  readonly steps = [
    { label: 'Commande reçue', icon: 'fas fa-receipt' },
    { label: 'En préparation', icon: 'fas fa-fire-burner' },
    { label: 'En route', icon: 'fas fa-motorcycle' },
    { label: 'Livrée', icon: 'fas fa-house' },
  ];

  readonly currentStep = signal(0);

  readonly orderId = computed(() => this.orderService.lastOrder()?.id ?? 'YF-2048');

  readonly progressPercent = computed(() => (this.currentStep() / 3) * 100);
  readonly fillWidth = computed(() => `${this.progressPercent() * 0.92}%`);
  readonly riderLeft = computed(() => `${4 + this.progressPercent() * 0.92}%`);
  readonly etaText = computed(() =>
    this.currentStep() === 3 ? 'Bon appétit ! يلا' : `${(3 - this.currentStep()) * 7} min`
  );

  private intervalId?: ReturnType<typeof setInterval>;

  ngOnInit(): void {
    this.intervalId = setInterval(() => {
      const next = (this.currentStep() + 1) % 4;
      this.currentStep.set(next);
      if (next === 3) {
        this.effects.launchConfetti();
      }
    }, 3800);
  }

  ngOnDestroy(): void {
    if (this.intervalId) clearInterval(this.intervalId);
  }
}
