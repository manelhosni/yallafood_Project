import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-home-footer',
  imports: [RouterLink],
  template: `
    <footer>
      <div class="container">
        <div class="row g-5">
          <div class="col-lg-4">
            <div class="fnm">Yalla<span>Food</span></div>
            <p class="fdesc">
              We bring the world's finest flavors together in a fast, friendly, and affordable
              experience. Every meal crafted with love.
            </p>
            <div class="fsoc">
              <a href="#" (click)="$event.preventDefault()"><i class="fab fa-facebook-f"></i></a>
              <a href="#" (click)="$event.preventDefault()"><i class="fab fa-instagram"></i></a>
              <a href="#" (click)="$event.preventDefault()"><i class="fab fa-twitter"></i></a>
              <a href="#" (click)="$event.preventDefault()"><i class="fab fa-youtube"></i></a>
              <a href="#" (click)="$event.preventDefault()"><i class="fab fa-tiktok"></i></a>
            </div>
          </div>
          <div class="col-sm-6 col-lg-2">
            <div class="ftit">Quick Links</div>
            <ul class="flinks ps-0">
              <li><a href="#hero"><i class="fas fa-chevron-right"></i>Home</a></li>
              <li><a href="#about"><i class="fas fa-chevron-right"></i>About Us</a></li>
              <li><a href="#menu"><i class="fas fa-chevron-right"></i>Our Menu</a></li>
              <li><a href="#reservation"><i class="fas fa-chevron-right"></i>Reservation</a></li>
              <li><a href="#blog"><i class="fas fa-chevron-right"></i>Blog</a></li>
              <li><a href="#contact-section"><i class="fas fa-chevron-right"></i>Contact</a></li>
            </ul>
          </div>
          <div class="col-sm-6 col-lg-2">
            <div class="ftit">Our Menu</div>
            <ul class="flinks ps-0">
              <li><a href="#menu"><i class="fas fa-chevron-right"></i>Burgers</a></li>
              <li><a href="#menu"><i class="fas fa-chevron-right"></i>Pizza</a></li>
              <li><a href="#menu"><i class="fas fa-chevron-right"></i>Fried Chicken</a></li>
              <li><a href="#menu"><i class="fas fa-chevron-right"></i>Wraps &amp; Rolls</a></li>
              <li><a href="#menu"><i class="fas fa-chevron-right"></i>Pasta</a></li>
              <li><a href="#menu"><i class="fas fa-chevron-right"></i>Desserts</a></li>
            </ul>
          </div>
          <div class="col-lg-4">
            <div class="ftit">Get In Touch</div>
            <div class="fci">
              <div class="fciico"><i class="fas fa-map-marker-alt"></i></div>
              <div class="fciinfo"><strong>Address</strong>42 Flavor Street, Manhattan, NY 10001</div>
            </div>
            <div class="fci">
              <div class="fciico"><i class="fas fa-phone-alt"></i></div>
              <div class="fciinfo"><strong>Phone</strong>+1 (800) 123-4567</div>
            </div>
            <div class="fci">
              <div class="fciico"><i class="fas fa-envelope"></i></div>
              <div class="fciinfo"><strong>Email</strong>hello&#64;yallafood.tn</div>
            </div>
            <div class="fci">
              <div class="fciico"><i class="fas fa-clock"></i></div>
              <div class="fciinfo"><strong>Hours</strong>Wed - Sun: 09 AM - 11 PM</div>
            </div>
          </div>
        </div>
      </div>
      <div class="fbot">
        <div class="container">
          <div class="d-flex justify-content-between align-items-center flex-wrap gap-2">
            <p>
              &copy; 2026 <span>YallaFood</span>. Made with
              <span><i class="fas fa-heart"></i></span> ·
              <a routerLink="/restaurants" class="mx-0">Restaurants</a>
            </p>
            <div>
              <a href="#" (click)="$event.preventDefault()">Privacy Policy</a>
              <a href="#" (click)="$event.preventDefault()">Terms</a>
              <a href="#" (click)="$event.preventDefault()">Cookies</a>
            </div>
          </div>
        </div>
      </div>
    </footer>
  `,
})
export class HomeFooterComponent {}
