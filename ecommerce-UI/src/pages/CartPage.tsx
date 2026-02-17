import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { services } from '../api/services';
import { useAppStore } from '../store/useAppStore';

type CartItem = {
  itemId: string;
  productId: string;
  sku: string;
  productName: string;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
};

type CartDto = {
  cartId: string;
  userId: string;
  items: CartItem[];
  subtotal: number;
  totalItems: number;
  currency: string;
};

function money(amount: number, code: string) {
  try {
    return new Intl.NumberFormat('en-US', { style: 'currency', currency: code }).format(amount);
  } catch {
    return `${code} ${amount.toFixed(2)}`;
  }
}

export function CartPage() {
  const navigate = useNavigate();
  const { token } = useAppStore();

  const [cart, setCart] = useState<CartDto | null>(null);
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState('');
  const [loading, setLoading] = useState(true);

  async function loadCart() {
    setLoading(true);
    const res = await services.cart.get();
    if ((res as any)?.cartId) {
      setCart(res as CartDto);
      setMessage('');
    } else {
      setCart(null);
      setMessage((res as any)?.message || 'Your cart is empty');
    }
    setLoading(false);
  }

  useEffect(() => {
    if (!token) {
      setLoading(false);
      return;
    }
    loadCart();
  }, [token]);

  async function updateQuantity(itemId: string, quantity: number) {
    setBusy(itemId);
    const res = await services.cart.updateItem(itemId, { quantity });
    if ((res as any)?.cartId) {
      setCart(res as CartDto);
      setMessage('');
    } else {
      setMessage((res as any)?.message || 'Update failed');
    }
    setBusy('');
  }

  async function removeItem(itemId: string) {
    setBusy(itemId);
    const res = await services.cart.removeItem(itemId);
    if ((res as any)?.cartId) {
      setCart(res as CartDto);
      setMessage('');
    } else {
      await loadCart();
    }
    setBusy('');
  }

  async function clearCart() {
    await services.cart.clear();
    await loadCart();
  }

  const canCheckout = useMemo(() => Boolean(cart && cart.items.length > 0), [cart]);

  if (!token) {
    return (
      <div className="page">
        <div className="empty-state">
          Please sign in to manage your cart.
          <div className="actions-row">
            <button type="button" onClick={() => navigate('/auth')}>Go to Login</button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="page">
      <section className="cart-head">
        <h2>Your cart</h2>
        <div className="actions-row">
          <button className="ghost" type="button" onClick={() => navigate('/')}>Continue shopping</button>
          <button type="button" onClick={() => navigate('/checkout')} disabled={!canCheckout}>Checkout</button>
        </div>
      </section>

      {loading ? <div className="empty-state">Loading cart...</div> : null}
      {!loading && !cart ? <div className="empty-state">{message || 'No items in cart.'}</div> : null}

      {cart ? (
        <section className="cart-layout">
          <div className="cart-list">
            {cart.items.map((item) => (
              <article className="cart-item" key={item.itemId}>
                <div>
                  <h3>{item.productName}</h3>
                  <div className="sku">SKU: {item.sku}</div>
                  <div className="hint">{money(item.unitPrice, cart.currency)} each</div>
                </div>
                <div className="qty-editor">
                  <button
                    className="ghost"
                    type="button"
                    onClick={() => updateQuantity(item.itemId, Math.max(1, item.quantity - 1))}
                    disabled={busy === item.itemId}
                  >
                    -
                  </button>
                  <span>{item.quantity}</span>
                  <button
                    className="ghost"
                    type="button"
                    onClick={() => updateQuantity(item.itemId, item.quantity + 1)}
                    disabled={busy === item.itemId}
                  >
                    +
                  </button>
                  <button className="linkish" type="button" onClick={() => removeItem(item.itemId)} disabled={busy === item.itemId}>
                    Remove
                  </button>
                </div>
                <div className="line-total">{money(item.lineTotal, cart.currency)}</div>
              </article>
            ))}
          </div>

          <aside className="summary-card">
            <h3>Summary</h3>
            <div><span>Items</span><strong>{cart.totalItems}</strong></div>
            <div><span>Subtotal</span><strong>{money(cart.subtotal, cart.currency)}</strong></div>
            <div className="actions-col">
              <button type="button" onClick={() => navigate('/checkout')} disabled={!canCheckout}>Proceed to checkout</button>
              <button className="ghost" type="button" onClick={clearCart}>Clear cart</button>
            </div>
          </aside>
        </section>
      ) : null}
    </div>
  );
}
