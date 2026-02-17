# ecommerce-UI

React + Vite frontend for your Java microservices ecommerce stack.

## Stack
- React + TypeScript
- Vite
- React Router
- TanStack Query
- Axios
- Zustand

## Run

```bash
cd /Users/bharatahirwar/Ecommerce/ecommerce-UI
cp .env.example .env
npm install
npm run dev
```

Open: `http://localhost:5173`

## Service URLs
Configure via `.env` for local/dev/prod:
- `VITE_USER_SERVICE_URL`
- `VITE_CATALOG_SERVICE_URL`
- `VITE_CART_SERVICE_URL`
- `VITE_CHECKOUT_SERVICE_URL`
- `VITE_ORDER_SERVICE_URL`
- `VITE_PAYMENT_SERVICE_URL`
- `VITE_INVENTORY_SERVICE_URL`

You can also update URLs at runtime from the **Settings** page.
