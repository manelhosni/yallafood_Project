export type UserRole = 'CLIENT' | 'RESTAURATEUR' | 'LIVREUR' | 'ADMIN';

export interface Dish {
  name: string;
  category: string;
  price: number;
  imageIndex: number;
}

export interface Restaurant {
  id: number;
  name: string;
  cuisine: string;
  rating: string;
  deliveryTime: string;
  coverImage: string;
  dishes: Dish[];
}

export interface RestaurantRecord {
  id: number;
  nom: string;
  adresse: string;
  telephone: string | null;
  horaireOuverture: string | null;
  horaireFermeture: string | null;
  idRestaurateur: number;
  disponible: boolean;
}

export interface MenuRecord {
  id: string;
  restaurantId: number;
  nom: string;
  description: string | null;
  statut: 'BROUILLON' | 'ACTIF' | 'INACTIF';
  imageUrl: string | null;
}

export interface MenuCategoryRecord {
  id: string;
  menuId?: string | null;
  nom: string;
  ordre: number;
}

export interface MenuDishRecord {
  id: string;
  menuId?: string | null;
  categorieIds: string[];
  nom: string;
  description: string | null;
  prix: number;
  imageUrl: string | null;
  disponible: boolean;
  tempsPreparation: number;
  allergenes: string | null;
}

export interface MenuCategoryWithDishes {
  categorie: MenuCategoryRecord;
  plats: MenuDishRecord[];
}

export interface CompleteMenuRecord {
  menu: MenuRecord;
  categories: MenuCategoryWithDishes[];
}

export interface CartItem {
  n: string;
  p: number;
  q: number;
  platId?: string;
}

export interface Cart {
  r: string;
  restaurantId?: number;
  items: CartItem[];
}

export interface UserProfile {
  subject: string;
  name: string;
  email: string;
  phone: string;
  address?: string;
  role: UserRole;
}

export type CommandeMode = 'LIVRAISON' | 'A_EMPORTER';

export type CommandeStatus =
  | 'EN_ATTENTE'
  | 'ACCEPTEE'
  | 'EN_PREPARATION'
  | 'PRETE'
  | 'EN_LIVRAISON'
  | 'LIVREE'
  | 'ANNULEE';

export interface CommandeLineRequest {
  platId: string;
  quantite: number;
}

export interface CommandeRequest {
  clientId: string;
  restaurantId: number;
  mode: CommandeMode;
  adresseLivraison: string;
  fraisLivraison: number;
  lignesCommande: CommandeLineRequest[];
}

export interface CommandeLineResponse {
  id: number;
  platId: string;
  quantite: number;
  prix: number;
  sousTotal: number;
}

export interface Order {
  id: number;
  clientId: string;
  restaurantId: number;
  mode: CommandeMode;
  adresseLivraison: string | null;
  fraisLivraison: number;
  lignesCommande: CommandeLineResponse[];
  montantTotal: number;
  dateCommande: string;
  statut: CommandeStatus;
}

export type CommandeResponse = Order;

export interface Notification {
  id: string;
  recipientRole: UserRole;
  recipientId: string | null;
  orderId: string | null;
  userId: string | null;
  type: string;
  titre: string;
  message: string;
  statutCommande: CommandeStatus | null;
  createdAt: string;
  updatedAt: string;
  referenceId: string | null;
  dateCreation: string;
  lu: boolean;
  statut: string;
  status: string;
  receivedAt: string;
}

export type NotificationRecord = Notification;

export interface NotificationPage {
  content: Notification[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  numberOfElements: number;
  first: boolean;
  last: boolean;
  empty: boolean;
}

export interface OrderRecord {
  id: string;
  r: string;
  items: CartItem[];
  name: string;
  tel: string;
  addr: string;
  pay: string;
}

export interface HomeCategory {
  filter: string;
  name: string;
  countLabel: string;
  image: string;
  delay: number;
}

export interface HomeMenuItem {
  categoryKey: string;
  categoryLabel: string;
  title: string;
  shortDesc: string;
  fullDesc: string;
  priceLabel: string;
  priceValue: number;
  oldPriceLabel: string;
  rating: number;
  reviews: number;
  calories: number;
  prepTime: number;
  image: string;
  badgeText?: string;
  badgeClass?: 'hot' | 'new' | '';
  tags: string[];
  delay: number;
  favorite?: boolean;
}

export interface GalleryItem {
  image: string;
  title: string;
  desc: string;
}

export interface Chef {
  name: string;
  role: string;
  experience: string;
  image: string;
  delay: number;
}

export interface Testimonial {
  text: string;
  author: string;
  role: string;
  image: string;
}

export interface TimelineEntry {
  year: string;
  title: string;
  desc: string;
}

export interface BlogPost {
  day: string;
  month: string;
  tag: string;
  title: string;
  author: string;
  comments: number;
  image: string;
  delay: number;
}

export interface RestoOrderRow {
  id: string;
  client: string;
  total: string;
  status: string;
  nextLabel: string;
  afterLabel: string;
  chipClass: 'hot' | 'ok';
  done: boolean;
}

export interface DeliveryTaskRow {
  id: string;
  pickup: string;
  address: string;
  status: string;
  nextLabel: string;
  afterLabel: string;
  afterNextLabel: string;
  chipClass: '' | 'ok' | 'hot';
  done: boolean;
}
