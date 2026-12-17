import { Component, OnDestroy, OnInit, signal } from '@angular/core';

@Component({
  selector: 'app-preloader',
  template: `
    @if (visible()) {
      <div id="yfLoad" [class.go]="leaving()">
        <div>
          <div class="road"><img src="img/rider.png" alt="" /></div>
          <b>Yalla… on arrive !</b>
        </div>
      </div>
    }
  `,
})
export class PreloaderComponent implements OnInit, OnDestroy {
  readonly visible = signal(true);
  readonly leaving = signal(false);

  private startTimer?: ReturnType<typeof setTimeout>;
  private hideTimer?: ReturnType<typeof setTimeout>;

  ngOnInit(): void {
    this.startTimer = setTimeout(() => {
      this.leaving.set(true);
      this.hideTimer = setTimeout(() => {
        this.visible.set(false);
      }, 1000);
    }, 900);
  }

  ngOnDestroy(): void {
    if (this.startTimer) clearTimeout(this.startTimer);
    if (this.hideTimer) clearTimeout(this.hideTimer);
  }
}
