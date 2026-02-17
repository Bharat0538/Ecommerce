import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { services } from '../api/services';
import { useAppStore } from '../store/useAppStore';

type OrderSummary = {
  orderId: string;
  orderNumber: string;
  status: string;
  paymentStatus: string;
  totalAmount: number;
  currency: string;
  createdAt?: string;
  confirmedAt?: string;
  estimatedDelivery?: string;
};

function money(amount: number, code: string) {
  try {
    return new Intl.NumberFormat('en-US', { style: 'currency', currency: code }).format(amount);
  } catch {
    return `${code} ${amount.toFixed(2)}`;
  }
}

function canCancelOrder(order: OrderSummary) {
  if (order.status === 'CANCELLED' || order.status === 'DELIVERED') return false;
  const base = order.confirmedAt || order.createdAt;
  if (!base) return true;
  const deadline = new Date(base).getTime() + 5 * 24 * 60 * 60 * 1000;
  return Date.now() <= deadline;
}

export function OrdersPage() {
  const navigate = useNavigate();
  const { token, context, setContext } = useAppStore();

  const [orders, setOrders] = useState<OrderSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState('');

  async function loadOrders(attempt = 0) {
    setLoading(true);
    const res = await services.order.list();
    const content = Array.isArray((res as any)?.content) ? (res as any).content : [];
    setOrders(content);

    const recentOrderId = context.orderId;
    if (recentOrderId && !content.some((o: OrderSummary) => o.orderId === recentOrderId) && attempt < 12) {
      setMessage('Order is being finalized, refreshing...');
      window.setTimeout(() => {
        loadOrders(attempt + 1);
      }, 500);
      return;
    }

    if (!context.orderId && content[0]?.orderId) {
      setContext({ orderId: content[0].orderId });
    }
    if (content.some((o: OrderSummary) => o.orderId === context.orderId)) {
      setMessage('');
    }
    setLoading(false);
  }

  useEffect(() => {
    if (!token) {
      setLoading(false);
      return;
    }
    loadOrders();
  }, [token]);

  async function cancel(order: OrderSummary) {
    const res = await services.order.cancel(order.orderId, {
      reason: 'Customer requested cancellation',
      additionalNotes: 'Cancelled from storefront UI',
    });

    if ((res as any)?.orderId) {
      setMessage(`Order ${order.orderNumber} cancelled`);
      await loadOrders();
      navigate(`/orders/${order.orderId}`);
    } else {
      setMessage((res as any)?.message || 'Cancel failed');
    }
  }

  const hasOrders = useMemo(() => orders.length > 0, [orders]);

  if (!token) {
    return (
      <div className="page">
        <div className="empty-state">
          Please sign in to see your orders.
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
        <h2>Your orders</h2>
        <div className="actions-row">
          <button className="ghost" type="button" onClick={() => navigate('/')}>Shop more</button>
        </div>
      </section>

      {message ? <div className="toast">{message}</div> : null}
      {loading ? <div className="empty-state">Loading orders...</div> : null}
      {!loading && !hasOrders ? <div className="empty-state">No orders yet. Place one from checkout.</div> : null}

      {!loading && hasOrders ? (
        <section className="orders-layout">
          <div className="orders-list">
            {orders.map((order) => {
              const cancellable = canCancelOrder(order);
              return (
                <article className="order-card" key={order.orderId}>
                  <div className="order-head">
                    <h3>{order.orderNumber}</h3>
                    <span className={`badge status-${order.status.toLowerCase()}`}>{order.status}</span>
                  </div>
                  <div className="hint">Payment: {order.paymentStatus}</div>
                  <div className="price">{money(order.totalAmount, order.currency || 'USD')}</div>
                  <div className="hint">Estimated delivery: {order.estimatedDelivery || 'N/A'}</div>
                  <div className="actions-row">
                    <button className="ghost" type="button" onClick={() => navigate(`/orders/${order.orderId}`)}>View details</button>
                    <button type="button" onClick={() => cancel(order)} disabled={!cancellable}>Cancel order</button>
                  </div>
                  {!cancellable ? <p className="hint">Cancel available only within 5 days from order confirmation.</p> : null}
                </article>
              );
            })}
          </div>
        </section>
      ) : null}
    </div>
  );
}
