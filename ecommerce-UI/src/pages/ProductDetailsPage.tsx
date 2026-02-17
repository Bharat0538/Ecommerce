import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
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
  attributes?: Record<string, unknown>;
};

function pickPrice(product: CatalogProduct) {
  const listPrice = product.prices?.find((p) => typeof p.amount === 'number' && (p.amount || 0) > 0);
  return {
    amount: listPrice?.amount ?? product.metadata?.price ?? 1,
    currency: listPrice?.currency ?? product.metadata?.currency ?? 'USD',
  };
}

function money(amount: number, code: string) {
  try {
    return new Intl.NumberFormat('en-US', { style: 'currency', currency: code }).format(amount);
  } catch {
    return `${code} ${amount.toFixed(2)}`;
  }
}

export function ProductDetailsPage() {
  const { token } = useAppStore();
  const { productId = '' } = useParams();
  const navigate = useNavigate();

  const [product, setProduct] = useState<CatalogProduct | null>(null);
  const [quantity, setQuantity] = useState(1);
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState('');

  useEffect(() => {
    let active = true;
    (async () => {
      const res = await services.catalog.productById(productId);
      if (!active) return;
      if ((res as any)?.id) {
        setProduct(res as CatalogProduct);
      } else {
        setProduct(null);
        setMsg((res as any)?.message || 'Product not found');
      }
    })();

    return () => {
      active = false;
    };
  }, [productId]);

  async function onAdd() {
    if (!product) return;
    if (!token) {
      navigate('/auth');
      return;
    }

    const price = pickPrice(product);
    setBusy(true);
    const res = await services.cart.addItem({
      productId: product.id,
      sku: product.sku,
      productName: product.name,
      quantity,
      unitPrice: price.amount,
      currency: price.currency,
    });
    if ((res as any)?.cartId) {
      setMsg('Item added to cart');
    } else {
      setMsg((res as any)?.message || 'Failed to add item');
    }
    setBusy(false);
  }

  if (!product) {
    return (
      <div className="page">
        <div className="empty-state">{msg || 'Loading product...'}</div>
      </div>
    );
  }

  const price = pickPrice(product);

  return (
    <div className="page">
      <button className="linkish" type="button" onClick={() => navigate(-1)}>
        Back
      </button>

      <section className="detail-card">
        <div className="detail-thumb">{product.name.slice(0, 1).toUpperCase()}</div>
        <div>
          <h2>{product.name}</h2>
          <div className="sku">SKU: {product.sku}</div>
          <div className="price big">{money(price.amount, price.currency)}</div>
          <p>{product.longDescription || product.shortDescription || 'No description available'}</p>

          {product.attributes ? (
            <div className="chips">
              {Object.entries(product.attributes).map(([k, v]) => (
                <span key={k} className="chip">{k}: {String(v)}</span>
              ))}
            </div>
          ) : null}

          <div className="qty-row">
            <label>
              Quantity
              <input
                type="number"
                min={1}
                max={20}
                value={quantity}
                onChange={(e) => setQuantity(Math.max(1, Number(e.target.value || 1)))}
              />
            </label>
            <button type="button" onClick={onAdd} disabled={busy}>
              {busy ? 'Adding...' : 'Add to cart'}
            </button>
          </div>

          {msg ? <p className="hint">{msg}</p> : null}
        </div>
      </section>
    </div>
  );
}
