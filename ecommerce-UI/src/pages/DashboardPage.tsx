import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { services } from '../api/services';
import { useAppStore } from '../store/useAppStore';

type CatalogProduct = {
  id: string;
  sku: string;
  name: string;
  shortDescription?: string;
  longDescription?: string;
  status?: string;
  prices?: Array<{ amount?: number; currency?: string }>;
  metadata?: { price?: number; currency?: string };
};

function pickPrice(product: CatalogProduct) {
  const listPrice = product.prices?.find((p) => typeof p.amount === 'number' && (p.amount || 0) > 0);
  const amount = listPrice?.amount ?? product.metadata?.price ?? 1;
  const currency = listPrice?.currency ?? product.metadata?.currency ?? 'USD';
  return { amount, currency };
}

function currency(amount: number, code: string) {
  try {
    return new Intl.NumberFormat('en-US', { style: 'currency', currency: code }).format(amount);
  } catch {
    return `${code} ${amount.toFixed(2)}`;
  }
}

export function DashboardPage() {
  const navigate = useNavigate();
  const { token } = useAppStore();
  const [products, setProducts] = useState<CatalogProduct[]>([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [busyProduct, setBusyProduct] = useState('');
  const [notice, setNotice] = useState('');

  useEffect(() => {
    let active = true;
    (async () => {
      setLoading(true);
      const res = await services.catalog.products();
      const content = Array.isArray((res as any)?.content) ? (res as any).content : [];
      if (active) {
        setProducts(content.filter((p: CatalogProduct) => p?.status !== 'INACTIVE'));
        setLoading(false);
      }
    })();

    return () => {
      active = false;
    };
  }, []);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return products;
    return products.filter((p) => `${p.name} ${p.sku} ${p.shortDescription || ''}`.toLowerCase().includes(q));
  }, [products, search]);

  async function addToCart(product: CatalogProduct) {
    if (!token) {
      navigate('/auth');
      return;
    }

    const { amount, currency: code } = pickPrice(product);
    setBusyProduct(product.id);
    const res = await services.cart.addItem({
      productId: product.id,
      sku: product.sku,
      productName: product.name,
      quantity: 1,
      unitPrice: amount,
      currency: code,
    });

    if ((res as any)?.cartId) {
      setNotice(`${product.name} added to cart`);
      window.setTimeout(() => setNotice(''), 1800);
    } else {
      setNotice((res as any)?.message || 'Failed to add item');
    }
    setBusyProduct('');
  }

  return (
    <div className="page">
      <section className="hero">
        <div>
          <h2>Find products and build your cart</h2>
          <p>Only active catalog products are shown here. Add from list, inspect details, then checkout.</p>
        </div>
        <input
          className="search"
          placeholder="Search by name, sku, description"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </section>

      {notice ? <div className="toast">{notice}</div> : null}

      {loading ? <div className="empty-state">Loading products...</div> : null}
      {!loading && filtered.length === 0 ? <div className="empty-state">No catalog products available right now.</div> : null}

      <section className="product-grid">
        {filtered.map((product) => {
          const price = pickPrice(product);
          return (
            <article className="product-card" key={product.id}>
              <div className="thumb">{product.name.slice(0, 1).toUpperCase()}</div>
              <div className="product-body">
                <div className="product-topline">
                  <h3>{product.name}</h3>
                  <span className="badge">{product.status || 'ACTIVE'}</span>
                </div>
                <p>{product.shortDescription || 'No description available'}</p>
                <div className="sku">SKU: {product.sku}</div>
                <div className="price">{currency(price.amount, price.currency)}</div>
              </div>
              <div className="card-actions">
                <button type="button" className="ghost" onClick={() => navigate(`/products/${product.id}`)}>
                  Details
                </button>
                <button
                  type="button"
                  onClick={() => addToCart(product)}
                  disabled={busyProduct === product.id}
                >
                  {busyProduct === product.id ? 'Adding...' : 'Add to cart'}
                </button>
              </div>
            </article>
          );
        })}
      </section>
    </div>
  );
}
