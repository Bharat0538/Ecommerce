import { apiCall } from './http';
import { useAppStore } from '../store/useAppStore';

const urls = () => useAppStore.getState().urls;

export const services = {
  user: {
    register: (payload: unknown) => apiCall('POST', `${urls().user}/api/v1/users/auth/register`, payload, false),
    login: (payload: unknown) => apiCall<{ accessToken?: string }>('POST', `${urls().user}/api/v1/users/auth/login`, payload, false),
    profile: () => apiCall('GET', `${urls().user}/api/v1/users/profile`),
    addresses: () => apiCall<any[]>('GET', `${urls().user}/api/v1/users/addresses`),
    addAddress: (payload: unknown) => apiCall('POST', `${urls().user}/api/v1/users/addresses`, payload),
    updateAddress: (addressId: string, payload: unknown) => apiCall('PUT', `${urls().user}/api/v1/users/addresses/${addressId}`, payload),
    deleteAddress: (addressId: string) => apiCall('DELETE', `${urls().user}/api/v1/users/addresses/${addressId}`),
  },
  catalog: {
    products: () => apiCall<any>('GET', `${urls().catalog}/api/v1/catalog/products?page=0&size=50&sort=newest`, undefined, false),
    productById: (id: string) => apiCall<any>('GET', `${urls().catalog}/api/v1/catalog/products/${id}`, undefined, false),
    search: (q: string) => apiCall<any>('GET', `${urls().catalog}/api/v1/catalog/search?q=${encodeURIComponent(q)}&page=0&size=50`, undefined, false),
    categories: () => apiCall<any[]>('GET', `${urls().catalog}/api/v1/catalog/categories`, undefined, false),
  },
  cart: {
    addItem: (payload: unknown) => apiCall('POST', `${urls().cart}/api/v1/cart/items`, payload),
    get: () => apiCall<any>('GET', `${urls().cart}/api/v1/cart`),
    updateItem: (itemId: string, payload: unknown) => apiCall('PUT', `${urls().cart}/api/v1/cart/items/${itemId}`, payload),
    removeItem: (itemId: string) => apiCall('DELETE', `${urls().cart}/api/v1/cart/items/${itemId}`),
    validate: () => apiCall('POST', `${urls().cart}/api/v1/cart/validate`, {}),
    clear: () => apiCall('DELETE', `${urls().cart}/api/v1/cart`),
  },
  checkout: {
    initiate: () => apiCall<any>('POST', `${urls().checkout}/api/v1/checkout/initiate`, {}),
    calculate: (payload: unknown) => apiCall<any>('POST', `${urls().checkout}/api/v1/checkout/calculate`, payload),
    placeOrder: (payload: unknown) => apiCall<any>('POST', `${urls().checkout}/api/v1/checkout/place-order`, payload),
  },
  order: {
    list: (params?: { status?: string }) => {
      const qp = new URLSearchParams({ page: '0', size: '20' });
      if (params?.status) qp.set('status', params.status);
      return apiCall<any>('GET', `${urls().order}/api/v1/orders?${qp.toString()}`);
    },
    detail: (orderId: string) => apiCall<any>('GET', `${urls().order}/api/v1/orders/${orderId}`),
    tracking: (orderId: string) => apiCall<any>('GET', `${urls().order}/api/v1/orders/${orderId}/tracking`),
    cancel: (orderId: string, payload: unknown) => apiCall<any>('POST', `${urls().order}/api/v1/orders/${orderId}/cancel`, payload),
  },
  payment: {
    process: (payload: unknown) => apiCall<any>('POST', `${urls().payment}/api/v1/payments/process`, payload),
    transaction: (transactionId: string) => apiCall<any>('GET', `${urls().payment}/api/v1/payments/transactions/${transactionId}`),
    refund: (payload: unknown) => apiCall<any>('POST', `${urls().payment}/api/v1/payments/refunds`, payload),
    getRefund: (refundId: string) => apiCall<any>('GET', `${urls().payment}/api/v1/payments/refunds/${refundId}`),
  },
  inventory: {
    upsert: (payload: unknown) => apiCall('POST', `${urls().inventory}/api/v1/inventory/admin/upsert`, payload, false),
    get: (productId: string) => apiCall<any>('GET', `${urls().inventory}/api/v1/inventory/products/${productId}`, undefined, false),
    check: (payload: unknown) => apiCall<any>('POST', `${urls().inventory}/api/v1/inventory/check-availability`, payload, false),
    reserve: (payload: unknown) => apiCall<any>('POST', `${urls().inventory}/api/v1/inventory/reserve`, payload),
    release: (payload: unknown) => apiCall<any>('POST', `${urls().inventory}/api/v1/inventory/release`, payload),
  },
};
