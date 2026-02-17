import { create } from 'zustand';

type ServiceUrls = {
  user: string;
  catalog: string;
  cart: string;
  checkout: string;
  order: string;
  payment: string;
  inventory: string;
};

type ContextState = {
  orderId: string;
  transactionId: string;
  refundId: string;
  reservationId: string;
  selectedAddressId: string;
  checkoutTotal: number;
};

type AppState = {
  urls: ServiceUrls;
  token: string;
  email: string;
  password: string;
  theme: 'light' | 'dark';
  context: ContextState;
  setUrls: (urls: ServiceUrls) => void;
  setSession: (email: string, password: string, token: string) => void;
  setTheme: (theme: 'light' | 'dark') => void;
  setContext: (context: Partial<ContextState>) => void;
  resetFlow: () => void;
};

const envUrls: ServiceUrls = {
  user: import.meta.env.VITE_USER_SERVICE_URL || import.meta.env.VITE_API_GATEWAY_URL || 'http://localhost:8080',
  catalog: import.meta.env.VITE_CATALOG_SERVICE_URL || import.meta.env.VITE_API_GATEWAY_URL || 'http://localhost:8080',
  cart: import.meta.env.VITE_CART_SERVICE_URL || import.meta.env.VITE_API_GATEWAY_URL || 'http://localhost:8080',
  checkout: import.meta.env.VITE_CHECKOUT_SERVICE_URL || import.meta.env.VITE_API_GATEWAY_URL || 'http://localhost:8080',
  order: import.meta.env.VITE_ORDER_SERVICE_URL || import.meta.env.VITE_API_GATEWAY_URL || 'http://localhost:8080',
  payment: import.meta.env.VITE_PAYMENT_SERVICE_URL || import.meta.env.VITE_API_GATEWAY_URL || 'http://localhost:8080',
  inventory: import.meta.env.VITE_INVENTORY_SERVICE_URL || import.meta.env.VITE_API_GATEWAY_URL || 'http://localhost:8080',
};

const key = 'ecommerce_ui_state_v2';

const emptyContext: ContextState = {
  orderId: '',
  transactionId: '',
  refundId: '',
  reservationId: '',
  selectedAddressId: '',
  checkoutTotal: 0,
};

function sanitizeUrls(input?: Partial<ServiceUrls>): ServiceUrls {
  const normalizeUrl = (value: string, fallback: string) => {
    const trimmed = String(value || '').trim();
    if (!trimmed) return fallback;
    if (/^https?:\/\//i.test(trimmed)) return trimmed;
    if (/^localhost:\d+$/i.test(trimmed) || /^127\.0\.0\.1:\d+$/i.test(trimmed)) {
      return `http://${trimmed}`;
    }
    return trimmed;
  };

  const merged: ServiceUrls = {
    user: normalizeUrl(String(input?.user ?? envUrls.user), envUrls.user),
    catalog: normalizeUrl(String(input?.catalog ?? envUrls.catalog), envUrls.catalog),
    cart: normalizeUrl(String(input?.cart ?? envUrls.cart), envUrls.cart),
    checkout: normalizeUrl(String(input?.checkout ?? envUrls.checkout), envUrls.checkout),
    order: normalizeUrl(String(input?.order ?? envUrls.order), envUrls.order),
    payment: normalizeUrl(String(input?.payment ?? envUrls.payment), envUrls.payment),
    inventory: normalizeUrl(String(input?.inventory ?? envUrls.inventory), envUrls.inventory),
  };

  const normalized = Object.fromEntries(
    Object.entries(merged).map(([k, v]) => [k, v || envUrls[k as keyof ServiceUrls]]),
  ) as ServiceUrls;

  const legacyDirectPorts = [':8081', ':8082', ':8083', ':8084', ':8085', ':8086', ':8087'];
  const hasLegacyDirectUrls = Object.values(normalized).some((u) =>
    legacyDirectPorts.some((p) => String(u).includes(p)),
  );
  return hasLegacyDirectUrls ? { ...envUrls } : normalized;
}

function loadInitial(): Pick<AppState, 'urls' | 'token' | 'email' | 'password' | 'theme' | 'context'> {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) {
      return {
        urls: envUrls,
        token: '',
        email: 'customer@example.com',
        password: 'SecurePass123!',
        theme: 'light',
        context: emptyContext,
      };
    }
    const parsed = JSON.parse(raw) as Partial<AppState>;
    const normalizedUrls = sanitizeUrls(parsed.urls);
    return {
      urls: normalizedUrls,
      token: parsed.token || '',
      email: parsed.email || 'customer@example.com',
      password: parsed.password || 'SecurePass123!',
      theme: parsed.theme === 'dark' ? 'dark' : 'light',
      context: { ...emptyContext, ...(parsed.context || {}) },
    };
  } catch {
    return {
      urls: envUrls,
      token: '',
      email: 'customer@example.com',
      password: 'SecurePass123!',
      theme: 'light',
      context: emptyContext,
    };
  }
}

function persist(state: Pick<AppState, 'urls' | 'token' | 'email' | 'password' | 'theme' | 'context'>) {
  localStorage.setItem(key, JSON.stringify(state));
}

const initial = loadInitial();

export const useAppStore = create<AppState>((set, get) => ({
  ...initial,
  setUrls: (urls) => {
    set({ urls: sanitizeUrls(urls) });
    const s = get();
    persist({ urls: s.urls, token: s.token, email: s.email, password: s.password, theme: s.theme, context: s.context });
  },
  setSession: (email, password, token) => {
    set({ email, password, token });
    const s = get();
    persist({ urls: s.urls, token: s.token, email: s.email, password: s.password, theme: s.theme, context: s.context });
  },
  setTheme: (theme) => {
    set({ theme });
    const s = get();
    persist({ urls: s.urls, token: s.token, email: s.email, password: s.password, theme: s.theme, context: s.context });
  },
  setContext: (ctx) => {
    set((state) => ({ context: { ...state.context, ...ctx } }));
    const s = get();
    persist({ urls: s.urls, token: s.token, email: s.email, password: s.password, theme: s.theme, context: s.context });
  },
  resetFlow: () => {
    set((state) => ({ context: { ...emptyContext }, token: state.token, email: state.email, password: state.password, theme: state.theme, urls: state.urls }));
    const s = get();
    persist({ urls: s.urls, token: s.token, email: s.email, password: s.password, theme: s.theme, context: s.context });
  },
}));

export type { ServiceUrls, ContextState };
