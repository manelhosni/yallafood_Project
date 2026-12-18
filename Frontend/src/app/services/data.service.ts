import { Injectable } from '@angular/core';
import {
  BlogPost,
  Chef,
  DeliveryTaskRow,
  GalleryItem,
  HomeCategory,
  HomeMenuItem,
  Restaurant,
  RestoOrderRow,
  Testimonial,
  TimelineEntry,
} from '../models/yalla.models';

@Injectable({ providedIn: 'root' })
export class DataService {
  readonly restaurants: Restaurant[] = [
    {
      id: 0,
      name: 'Dar Zargouni',
      cuisine: 'Tunisienne',
      rating: '4.8',
      deliveryTime: '25 min',
      coverImage: 'img/menu/1.jpg',
      dishes: [
        { name: "Brik à l'œuf", category: 'Entrées', price: 3.5, imageIndex: 1 },
        { name: 'Salade méchouia', category: 'Entrées', price: 6, imageIndex: 2 },
        { name: 'Couscous agneau', category: 'Plats', price: 18, imageIndex: 3 },
        { name: 'Kafteji', category: 'Plats', price: 12, imageIndex: 4 },
        { name: 'Makroudh', category: 'Desserts', price: 4, imageIndex: 5 },
        { name: 'Assida zgougou', category: 'Desserts', price: 6, imageIndex: 6 },
      ],
    },
    {
      id: 1,
      name: 'Pizza Carthage',
      cuisine: 'Pizza',
      rating: '4.7',
      deliveryTime: '30 min',
      coverImage: 'img/menu/2.jpg',
      dishes: [
        { name: 'Bruschetta', category: 'Entrées', price: 7, imageIndex: 2 },
        { name: 'Margherita', category: 'Plats', price: 14, imageIndex: 2 },
        { name: 'Harissa-thon', category: 'Plats', price: 17, imageIndex: 3 },
        { name: 'Tiramisu', category: 'Desserts', price: 8, imageIndex: 6 },
      ],
    },
    {
      id: 2,
      name: 'Chawarma El Medina',
      cuisine: 'Fast-food',
      rating: '4.9',
      deliveryTime: '20 min',
      coverImage: 'img/menu/3.jpg',
      dishes: [
        { name: 'Chawarma poulet', category: 'Plats', price: 9, imageIndex: 3 },
        { name: 'Chawarma mixte', category: 'Plats', price: 11, imageIndex: 4 },
        { name: 'Frites cheddar', category: 'Entrées', price: 6, imageIndex: 5 },
        { name: 'Milkshake', category: 'Desserts', price: 7, imageIndex: 6 },
      ],
    },
    {
      id: 3,
      name: 'Le Sidi Bou',
      cuisine: 'Grillades',
      rating: '4.6',
      deliveryTime: '35 min',
      coverImage: 'img/menu/4.jpg',
      dishes: [
        { name: 'Mezzé', category: 'Entrées', price: 10, imageIndex: 1 },
        { name: 'Mixed grill', category: 'Plats', price: 28, imageIndex: 4 },
        { name: 'Côtelettes', category: 'Plats', price: 24, imageIndex: 3 },
        { name: 'Baklawa', category: 'Desserts', price: 6, imageIndex: 5 },
      ],
    },
    {
      id: 4,
      name: 'Fricassé Express',
      cuisine: 'Street-food',
      rating: '4.8',
      deliveryTime: '15 min',
      coverImage: 'img/menu/5.jpg',
      dishes: [
        { name: 'Fricassé thon', category: 'Plats', price: 2.5, imageIndex: 5 },
        { name: 'Fricassé royal', category: 'Plats', price: 3.5, imageIndex: 5 },
        { name: 'Lablabi', category: 'Entrées', price: 5, imageIndex: 1 },
        { name: 'Bambalouni', category: 'Desserts', price: 2, imageIndex: 6 },
      ],
    },
    {
      id: 5,
      name: 'Délices de Sfax',
      cuisine: 'Pâtisserie',
      rating: '4.9',
      deliveryTime: '30 min',
      coverImage: 'img/menu/6.jpg',
      dishes: [
        { name: 'Kaak warka', category: 'Desserts', price: 12, imageIndex: 6 },
        { name: 'Ghribia', category: 'Desserts', price: 8, imageIndex: 5 },
        { name: 'Baklawa mix', category: 'Desserts', price: 15, imageIndex: 6 },
        { name: 'Thé à la menthe', category: 'Entrées', price: 3, imageIndex: 1 },
      ],
    },
  ];

  readonly marqueeItems: string[] = [
    'Crispy Fried Chicken',
    'Gourmet Burgers',
    'Artisan Pizzas',
    'Fresh Wraps & Rolls',
    'Loaded Fries',
    'Ice Cream Shakes',
    'Grilled Sandwiches',
  ];

  readonly homeCategories: HomeCategory[] = [
    { filter: 'all', name: 'All Items', countLabel: '99 items', image: 'img/category/1.jpg', delay: 0 },
    { filter: 'burgers', name: 'Burgers', countLabel: '24 items', image: 'img/category/2.jpg', delay: 70 },
    { filter: 'pizza', name: 'Pizza', countLabel: '18 items', image: 'img/category/3.jpg', delay: 140 },
    { filter: 'chicken', name: 'Fried Chicken', countLabel: '15 items', image: 'img/category/4.jpg', delay: 210 },
    { filter: 'wraps', name: 'Wraps', countLabel: '12 items', image: 'img/category/5.jpg', delay: 280 },
    { filter: 'desserts', name: 'Desserts', countLabel: '20 items', image: 'img/category/6.jpg', delay: 350 },
  ];

  readonly homeMenuItems: HomeMenuItem[] = [
    {
      categoryKey: 'burgers',
      categoryLabel: 'Burgers',
      title: 'Classic Smash Burger',
      shortDesc: 'Double smashed patty, cheddar, caramelized onions, pickles & special sauce',
      fullDesc:
        'Double smashed patty, cheddar cheese, caramelized onions, house pickles and our legendary special sauce. Made fresh to order on a toasted brioche bun.',
      priceLabel: '$14.99',
      priceValue: 14.99,
      oldPriceLabel: '$18.99',
      rating: 4.9,
      reviews: 128,
      calories: 620,
      prepTime: 12,
      image: 'img/menu/1.jpg',
      badgeText: 'Hot',
      badgeClass: 'hot',
      tags: ['Spicy', 'Bestseller', 'Beef'],
      delay: 0,
    },
    {
      categoryKey: 'pizza',
      categoryLabel: 'Pizza',
      title: 'Margherita Royale',
      shortDesc: 'San Marzano tomatoes, buffalo mozzarella, basil & truffle oil on sourdough',
      fullDesc:
        'San Marzano tomatoes, fresh buffalo mozzarella, fragrant basil leaves, drizzled with Italian truffle oil on a hand-stretched sourdough base.',
      priceLabel: '$19.99',
      priceValue: 19.99,
      oldPriceLabel: '$24.99',
      rating: 4.8,
      reviews: 95,
      calories: 480,
      prepTime: 18,
      image: 'img/menu/2.jpg',
      badgeText: 'New',
      badgeClass: 'new',
      tags: ['Vegetarian', 'New', 'Italian'],
      delay: 80,
    },
    {
      categoryKey: 'chicken',
      categoryLabel: 'Chicken',
      title: 'Nashville Hot Chicken',
      shortDesc: 'Crispy fried chicken in fiery Nashville spice blend with honey drizzle',
      fullDesc:
        'Extra-crispy fried chicken tossed in our signature fiery Nashville spice blend, served with honey drizzle and house pickles on a toasted brioche bun.',
      priceLabel: '$12.99',
      priceValue: 12.99,
      oldPriceLabel: '$16.99',
      rating: 5.0,
      reviews: 210,
      calories: 710,
      prepTime: 15,
      image: 'img/menu/3.jpg',
      badgeText: 'Best Seller',
      badgeClass: '',
      tags: ['Spicy', 'Bestseller', 'Crispy'],
      delay: 160,
    },
    {
      categoryKey: 'wraps',
      categoryLabel: 'Wraps',
      title: 'Loaded Fajita Wrap',
      shortDesc: 'Grilled chicken, peppers, sour cream & guacamole in a warm tortilla',
      fullDesc:
        'Grilled chicken strips, sautéed bell peppers and onions, sour cream, fresh guacamole and salsa wrapped in a warm flour tortilla with melted cheddar.',
      priceLabel: '$10.99',
      priceValue: 10.99,
      oldPriceLabel: '',
      rating: 4.5,
      reviews: 74,
      calories: 520,
      prepTime: 10,
      image: 'img/menu/4.jpg',
      tags: ['Grilled', 'Fresh', 'Mexican'],
      delay: 0,
    },
    {
      categoryKey: 'desserts',
      categoryLabel: 'Desserts',
      title: 'Nutella Lava Cake',
      shortDesc: 'Molten chocolate cake with Nutella center, vanilla ice cream & caramel',
      fullDesc:
        'Warm molten chocolate cake with a gooey Nutella center, served alongside Madagascar vanilla bean ice cream with salted caramel drizzle and fresh berries.',
      priceLabel: '$8.99',
      priceValue: 8.99,
      oldPriceLabel: '$11.99',
      rating: 4.9,
      reviews: 56,
      calories: 390,
      prepTime: 8,
      image: 'img/menu/5.jpg',
      badgeText: 'New',
      badgeClass: 'new',
      tags: ['Sweet', 'New', 'Chocolate'],
      delay: 80,
    },
    {
      categoryKey: 'pasta',
      categoryLabel: 'Pasta',
      title: 'Truffle Mushroom Pasta',
      shortDesc: 'Al dente tagliatelle, wild mushrooms, black truffle, parmesan & thyme',
      fullDesc:
        'Al dente tagliatelle tossed with mixed wild mushrooms, freshly shaved black truffle, aged parmesan, fresh thyme and a touch of cream in garlic butter.',
      priceLabel: '$16.99',
      priceValue: 16.99,
      oldPriceLabel: '',
      rating: 4.9,
      reviews: 88,
      calories: 560,
      prepTime: 20,
      image: 'img/menu/6.jpg',
      badgeText: "Chef's Pick",
      badgeClass: 'hot',
      tags: ['Vegetarian', "Chef's Pick", 'Italian'],
      delay: 160,
    },
  ];

  readonly searchCategories = [
    { key: 'all', label: 'All Items', image: 'img/menu/1.jpg' },
    { key: 'burgers', label: 'Burgers', image: 'img/menu/1.jpg' },
    { key: 'pizza', label: 'Pizza', image: 'img/menu/2.jpg' },
    { key: 'chicken', label: 'Chicken', image: 'img/menu/3.jpg' },
    { key: 'wraps', label: 'Wraps', image: 'img/menu/4.jpg' },
    { key: 'pasta', label: 'Pasta', image: 'img/menu/5.jpg' },
    { key: 'desserts', label: 'Desserts', image: 'img/menu/6.jpg' },
  ];

  readonly trendingSearches: string[] = [
    'Smash Burger',
    'Nashville Chicken',
    'Truffle Pizza',
    'Lava Cake',
    'Loaded Fries',
    'Mango Shake',
  ];

  readonly galleryItems: GalleryItem[] = [
    {
      image: 'img/portfolio/work1.jpg',
      title: 'Gourmet Burgers',
      desc: 'Our award-winning smash burgers, hand-crafted with 100% premium beef, aged cheddar and house-made sauces.',
    },
    {
      image: 'img/portfolio/work2.jpg',
      title: 'Wood-Fired Pizza',
      desc: 'Authentic Neapolitan-style pizzas fired at 900deg F in our wood-burning stone oven for the perfect char.',
    },
    {
      image: 'img/portfolio/work3.jpg',
      title: 'Crispy Fried Chicken',
      desc: 'Double-brined, hand-battered chicken fried to golden perfection using our 15-spice secret blend.',
    },
    {
      image: 'img/portfolio/work4.jpg',
      title: 'Sweet Desserts',
      desc: 'Handcrafted desserts - from molten lava cakes to artisan ice cream sundaes and seasonal pastries.',
    },
    {
      image: 'img/portfolio/work5.jpg',
      title: 'Fresh Wraps & Rolls',
      desc: 'Loaded fresh wraps packed with grilled proteins, crunchy vegetables and our house-made sauces.',
    },
  ];

  readonly timelineEntries: TimelineEntry[] = [
    {
      year: '2012',
      title: 'Evolution of Restaurants',
      desc: 'YallaFood opens its first 20-seat diner on Flavor Street. Within 3 months, lines stretch around the block every evening as word of our food spreads.',
    },
    {
      year: '2015',
      title: 'Fine Dining & The Concept',
      desc: 'Expanding the vision - we introduced our signature tasting menu and hired our first Michelin-trained chef, elevating our craft to remarkable new heights.',
    },
    {
      year: '2019',
      title: 'Modern Fast Food Origins',
      desc: 'Launched our signature fast-food line, merging gourmet quality with speed and convenience. Within 6 months we won 3 prestigious culinary awards nationally.',
    },
    {
      year: '2026',
      title: 'National Expansion',
      desc: 'Now operating in 8 cities across the US with an online delivery platform handling 10,000+ orders weekly - and growing every single day.',
    },
  ];

  readonly chefs: Chef[] = [
    { name: 'Alice Mortal', role: 'Head Chef', experience: '12 years experience', image: 'img/chefs/1.jpg', delay: 0 },
    { name: 'Michael Corn', role: 'Grill Master', experience: '8 years experience', image: 'img/chefs/2.jpg', delay: 80 },
    { name: 'Faz Chowdel', role: 'Pastry Chef', experience: '10 years experience', image: 'img/chefs/3.jpg', delay: 160 },
    { name: 'William Latnum', role: 'Pizza Artisan', experience: '9 years experience', image: 'img/chefs/4.jpg', delay: 240 },
  ];

  readonly testimonials: Testimonial[] = [
    {
      text: "Honestly the best burgers I've ever had. The smash burger is incredible - perfectly crispy edges, juicy inside, and those pickles! We come every Friday now.",
      author: 'Monica Wilber',
      role: 'Regular Customer',
      image: 'img/testimonial/1.jpg',
    },
    {
      text: 'Ordered delivery and the food arrived hot and fresh in 22 minutes. Portions are generous. YallaFood has become my go-to comfort food spot without question.',
      author: 'Cameron Fox',
      role: 'Food Blogger',
      image: 'img/testimonial/2.jpg',
    },
    {
      text: "The truffle pasta blew my mind. I didn't expect that quality from a fast food place. Great ambiance, super friendly staff. Highly recommended!",
      author: 'Priya Sharma',
      role: 'Food Enthusiast',
      image: 'img/testimonial/3.jpg',
    },
    {
      text: 'Catered our office party of 50 people and everything was flawless. Fresh, delicious, on time and well presented. Nashville chicken was the absolute star!',
      author: 'David Park',
      role: 'Corporate Client',
      image: 'img/testimonial/4.jpg',
    },
  ];

  readonly blogPosts: BlogPost[] = [
    {
      day: '14',
      month: 'Mar',
      tag: 'Food & Health',
      title: 'Healthy Fast Food: A Myth or Beautiful Reality',
      author: 'James Writer',
      comments: 24,
      image: 'img/blog/1.jpg',
      delay: 0,
    },
    {
      day: '28',
      month: 'Feb',
      tag: 'Food Science',
      title: "Is Fast Food Getting Healthier? Here's What We Found",
      author: 'Sarah Grain',
      comments: 18,
      image: 'img/blog/2.jpg',
      delay: 80,
    },
    {
      day: '05',
      month: 'Jan',
      tag: 'Recipes',
      title: "Innovative Hot Chickpeas Flake Crackin' Recipe at Home",
      author: 'Chef Marcus',
      comments: 32,
      image: 'img/blog/3.jpg',
      delay: 160,
    },
  ];

  readonly initialRestoOrders: RestoOrderRow[] = [
    {
      id: 'YF-2048',
      client: 'Sarra B.',
      total: '32 DT',
      status: 'Nouvelle',
      nextLabel: 'Acceptée',
      afterLabel: 'Prête',
      chipClass: 'hot',
      done: false,
    },
    {
      id: 'YF-2049',
      client: 'Yassine M.',
      total: '21 DT',
      status: 'Nouvelle',
      nextLabel: 'Acceptée',
      afterLabel: 'Prête',
      chipClass: 'hot',
      done: false,
    },
  ];

  readonly initialDeliveryTasks: DeliveryTaskRow[] = [
    {
      id: 'YF-2048',
      pickup: 'Dar Zargouni',
      address: 'La Marsa',
      status: 'Attribuée',
      nextLabel: 'Récupérée',
      afterLabel: 'En route',
      afterNextLabel: 'Livrée',
      chipClass: '',
      done: false,
    },
    {
      id: 'YF-2051',
      pickup: 'Pizza Carthage',
      address: 'Ariana',
      status: 'Attribuée',
      nextLabel: 'Récupérée',
      afterLabel: 'En route',
      afterNextLabel: 'Livrée',
      chipClass: '',
      done: false,
    },
  ];

  getRestaurantById(id: number): Restaurant {
    return this.restaurants[id] ?? this.restaurants[0];
  }
}
