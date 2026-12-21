import {
  AfterViewInit,
  Component,
  ElementRef,
  HostListener,
  OnDestroy,
  OnInit,
  ViewChild,
  computed,
  inject,
  signal,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { HomeMenuItem } from '../../models/yalla.models';
import { CartService } from '../../services/cart.service';
import { DataService } from '../../services/data.service';

interface SwiperInstance {
  destroy: (deleteInstance?: boolean, cleanStyles?: boolean) => void;
}

declare const Swiper: new (
  el: HTMLElement | string,
  options: Record<string, unknown>
) => SwiperInstance;

@Component({
  selector: 'app-home',
  imports: [FormsModule, RouterLink],
  templateUrl: './home.html',
})
export class HomeComponent implements OnInit, AfterViewInit, OnDestroy {
  readonly data = inject(DataService);
  private readonly cart = inject(CartService);

  @ViewChild('tesSwiperEl') tesSwiperEl?: ElementRef<HTMLElement>;

  readonly menuFilters = [
    { key: 'all', label: 'All' },
    { key: 'burgers', label: 'Burgers' },
    { key: 'pizza', label: 'Pizza' },
    { key: 'chicken', label: 'Chicken' },
    { key: 'wraps', label: 'Wraps' },
    { key: 'desserts', label: 'Desserts' },
    { key: 'pasta', label: 'Pasta' },
  ];

  readonly activeFilter = signal('all');
  readonly favorites = signal<Set<string>>(new Set());

  readonly searchOpen = signal(false);
  readonly searchQuery = signal('');
  readonly activeSearchCat = signal('all');

  readonly selectedMenuItem = signal<HomeMenuItem | null>(null);
  readonly modalQty = signal(1);
  readonly addedFeedback = signal(false);

  readonly galleryOpen = signal(false);
  readonly galleryIndex = signal(0);
  readonly currentGalleryItem = computed(
    () => this.data.galleryItems[this.galleryIndex()] ?? this.data.galleryItems[0]
  );

  readonly countdownH = signal('08');
  readonly countdownM = signal('45');
  readonly countdownS = signal('30');

  readonly resSubmitting = signal(false);
  readonly resSuccess = signal(false);

  readonly ctcSubmitting = signal(false);
  readonly ctcSuccess = signal(false);

  newsletterEmail = '';
  readonly nlSubscribed = signal(false);

  readonly statClients = signal(850);
  readonly statDishes = signal(120);
  readonly statRestaurants = signal(15);
  readonly statDrivers = signal(12);

  readonly showBackToTop = signal(false);

  private cH = 8;
  private cM = 45;
  private cS = 30;
  private statsAnimated = false;
  private swiper?: SwiperInstance;
  private intervals: ReturnType<typeof setInterval>[] = [];
  private timeouts: ReturnType<typeof setTimeout>[] = [];

  ngOnInit(): void {
    const countdownIv = setInterval(() => {
      this.cS--;
      if (this.cS < 0) {
        this.cS = 59;
        this.cM--;
      }
      if (this.cM < 0) {
        this.cM = 59;
        this.cH--;
      }
      if (this.cH < 0) {
        this.cH = 8;
        this.cM = 45;
        this.cS = 30;
      }
      this.countdownH.set(String(this.cH).padStart(2, '0'));
      this.countdownM.set(String(this.cM).padStart(2, '0'));
      this.countdownS.set(String(this.cS).padStart(2, '0'));
    }, 1000);
    this.intervals.push(countdownIv);
  }

  ngAfterViewInit(): void {
    if (typeof Swiper !== 'undefined' && this.tesSwiperEl) {
      this.swiper = new Swiper(this.tesSwiperEl.nativeElement, {
        slidesPerView: 1,
        spaceBetween: 22,
        loop: true,
        autoplay: {
          delay: 4000,
          disableOnInteraction: false,
        },
        pagination: {
          el: this.tesSwiperEl.nativeElement.querySelector('.swiper-pagination'),
          clickable: true,
        },
        breakpoints: {
          640: { slidesPerView: 2 },
          1024: { slidesPerView: 3 },
        },
      });
    }
  }

  ngOnDestroy(): void {
    this.intervals.forEach((iv) => clearInterval(iv));
    this.timeouts.forEach((t) => clearTimeout(t));
    if (this.swiper) {
      this.swiper.destroy(true, true);
    }
    document.body.style.overflow = '';
  }

  @HostListener('window:scroll')
  onWindowScroll(): void {
    this.showBackToTop.set(window.scrollY > 300);

    const hero = document.getElementById('hero');
    if (!this.statsAnimated && hero && window.scrollY > hero.offsetHeight - 300) {
      this.statsAnimated = true;
      this.animateStat(850, (v) => this.statClients.set(v));
      this.animateStat(120, (v) => this.statDishes.set(v));
      this.animateStat(15, (v) => this.statRestaurants.set(v));
      this.animateStat(12, (v) => this.statDrivers.set(v));
    }
  }

  @HostListener('document:keydown', ['$event'])
  onKeyDown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      this.closeSearch();
      this.closeMenuModal();
      this.closeGallery();
    }
  }

  scrollToTop(): void {
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  scrollToSection(event: Event, sectionId: string): void {
    event.preventDefault();
    const target = document.getElementById(sectionId);
    if (target) {
      window.scrollTo({ top: target.offsetTop - 78, behavior: 'smooth' });
    }
  }

  filterFromCategory(filter: string): void {
    const menuEl = document.getElementById('menu');
    if (menuEl) {
      window.scrollTo({ top: menuEl.offsetTop - 80, behavior: 'smooth' });
    }
    const t = setTimeout(() => this.activeFilter.set(filter), 420);
    this.timeouts.push(t);
  }

  setFilter(filter: string): void {
    this.activeFilter.set(filter);
  }

  isItemVisible(categoryKey: string): boolean {
    const f = this.activeFilter();
    return f === 'all' || f === categoryKey;
  }

  isFavorite(title: string): boolean {
    return this.favorites().has(title);
  }

  toggleFavorite(event: Event, title: string): void {
    event.stopPropagation();
    this.favorites.update((prev) => {
      const next = new Set(prev);
      if (next.has(title)) {
        next.delete(title);
      } else {
        next.add(title);
      }
      return next;
    });
  }

  openMenuModal(item: HomeMenuItem, event?: Event): void {
    if (event) event.stopPropagation();
    this.selectedMenuItem.set(item);
    this.modalQty.set(1);
    this.addedFeedback.set(false);
    document.body.style.overflow = 'hidden';
  }

  closeMenuModal(): void {
    this.selectedMenuItem.set(null);
    document.body.style.overflow = '';
  }

  onMenuBackdropClick(event: MouseEvent): void {
    if ((event.target as HTMLElement).id === 'menuPop') {
      this.closeMenuModal();
    }
  }

  changeModalQty(delta: number): void {
    this.modalQty.update((q) => Math.max(1, q + delta));
  }

  addModalItemToCart(): void {
    const item = this.selectedMenuItem();
    if (!item || this.addedFeedback()) return;

    this.cart.addItem('YallaFood', item.title, item.priceValue, this.modalQty());
    this.addedFeedback.set(true);

    const t = setTimeout(() => {
      this.closeMenuModal();
      this.addedFeedback.set(false);
    }, 1000);
    this.timeouts.push(t);
  }

  fullStars(rating: number): number[] {
    return Array(Math.round(rating)).fill(0);
  }

  emptyStars(rating: number): number[] {
    return Array(Math.max(0, 5 - Math.round(rating))).fill(0);
  }

  openGallery(index: number): void {
    this.galleryIndex.set(index);
    this.galleryOpen.set(true);
    document.body.style.overflow = 'hidden';
  }

  closeGallery(): void {
    this.galleryOpen.set(false);
    document.body.style.overflow = '';
  }

  onGalleryBackdropClick(event: MouseEvent): void {
    if ((event.target as HTMLElement).id === 'galPop') {
      this.closeGallery();
    }
  }

  prevGallery(): void {
    const len = this.data.galleryItems.length;
    this.galleryIndex.update((i) => (i - 1 + len) % len);
  }

  nextGallery(): void {
    const len = this.data.galleryItems.length;
    this.galleryIndex.update((i) => (i + 1) % len);
  }

  closeSearch(): void {
    this.searchOpen.set(false);
    document.body.style.overflow = '';
  }

  onSearchBackdropClick(event: MouseEvent): void {
    if ((event.target as HTMLElement).id === 'searchOv') {
      this.closeSearch();
    }
  }

  selectSearchCat(key: string): void {
    this.activeSearchCat.set(key);
    this.closeSearch();
    const t = setTimeout(() => {
      this.activeFilter.set(key);
      document.getElementById('menu')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }, 300);
    this.timeouts.push(t);
  }

  pickTrending(term: string): void {
    this.searchQuery.set(term);
  }

  submitReservation(): void {
    if (this.resSubmitting()) return;
    this.resSubmitting.set(true);
    const t = setTimeout(() => {
      this.resSubmitting.set(false);
      this.resSuccess.set(true);
      const t2 = setTimeout(() => {
        document.getElementById('resOk')?.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
      }, 50);
      this.timeouts.push(t2);
    }, 1500);
    this.timeouts.push(t);
  }

  submitContact(): void {
    if (this.ctcSubmitting()) return;
    this.ctcSubmitting.set(true);
    const t = setTimeout(() => {
      this.ctcSubmitting.set(false);
      this.ctcSuccess.set(true);
      const t2 = setTimeout(() => {
        document.getElementById('ctcOk')?.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
      }, 50);
      this.timeouts.push(t2);
    }, 1500);
    this.timeouts.push(t);
  }

  subscribeNewsletter(): void {
    if (!this.newsletterEmail || !this.newsletterEmail.includes('@')) return;
    this.nlSubscribed.set(true);
    this.newsletterEmail = '';
    const t = setTimeout(() => this.nlSubscribed.set(false), 3000);
    this.timeouts.push(t);
  }

  private animateStat(target: number, setter: (v: number) => void): void {
    let current = 0;
    const step = Math.ceil(target / 55);
    const iv = setInterval(() => {
      current += step;
      if (current >= target) {
        current = target;
        clearInterval(iv);
      }
      setter(current);
    }, 1400 / 55);
    this.intervals.push(iv);
  }
}
