import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { services } from '../api/services';
import { useAppStore } from '../store/useAppStore';

function money(amount: number, code: string) {
  try {
    return new Intl.NumberFormat('en-US', { style: 'currency', currency: code }).format(amount);
  } catch {
    return `${code} ${amount.toFixed(2)}`;
  }
}

function addressLine(a: any) {
  if (!a) return 'N/A';
  const parts = [a.fullName, a.phoneNumber, a.addressLine1, a.addressLine2, a.city, a.state, a.postalCode, a.country]
    .filter((v) => v && String(v).trim().length > 0);
  return parts.length ? parts.join(', ') : 'N/A';
}

export function OrderDetailsPage() {
  const navigate = useNavigate();
  const { orderId = '' } = useParams();
  const { token, setContext } = useAppStore();

  const [order, setOrder] = useState<any>(null);
  const [tracking, setTracking] = useState<any>(null);
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState('');

  async function load(attempt = 0) {
    if (!orderId) {
      setMessage('Order id missing');
      setLoading(false);
      return;
    }
    setLoading(true);
    const [detailRes, trackingRes] = await Promise.all([
      services.order.detail(orderId),
      services.order.tracking(orderId),
    ]);

    if ((detailRes as any)?.orderId) {
      setOrder(detailRes);
      setContext({ orderId: (detailRes as any).orderId });
    } else {
      const shouldRetry = (detailRes as any)?.status === 404 || (detailRes as any)?.message?.toLowerCase?.().includes('not found');
      if (shouldRetry && attempt < 12) {
        window.setTimeout(() => {
          load(attempt + 1);
        }, 500);
        return;
      }
      setOrder(null);
      setMessage((detailRes as any)?.message || 'Unable to fetch order details');
    }

    if ((trackingRes as any)?.orderId) {
      setTracking(trackingRes);
    } else {
      setTracking(null);
    }
    setLoading(false);
  }

  useEffect(() => {
    if (!token) {
      setLoading(false);
      return;
    }
    load();
  }, [token, orderId]);

  if (!token) {
    return (
      <div className="page">
        <div className="empty-state">
          Please sign in to view order details.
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
        <h2>Order details</h2>
        <div className="actions-row">
          <button className="ghost" type="button" onClick={() => navigate('/orders')}>Back to orders</button>
        </div>
      </section>

      {loading ? <div className="empty-state">Loading order details...</div> : null}
      {!loading && !order ? <div className="empty-state">{message || 'Order not found.'}</div> : null}

      {!loading && order ? (
        <section className="orders-layout">
          <article className="panel-lite">
            <h3>{order.orderNumber}</h3>
            <div className="hint">Order ID: {order.orderId}</div>
            <div className="hint">Status: {order.status}</div>
            <div className="hint">Payment: {order.paymentStatus}</div>
            <div className="price">{money(Number(order.totalAmount || 0), order.currency || 'USD')}</div>
            <div className="hint">Created: {order.createdAt || 'N/A'}</div>
            <div className="hint">Confirmed: {order.confirmedAt || 'N/A'}</div>
            <div className="hint">Estimated delivery: {order.estimatedDelivery || 'N/A'}</div>

            <h4>Items</h4>
            <div className="orders-list">
              {(order.items || []).map((item: any) => (
                <article className="order-card" key={item.orderItemId || item.productId}>
                  <div className="order-head">
                    <h3>{item.productName}</h3>
                    <span className="badge">{item.quantity} x</span>
                  </div>
                  <div className="hint">SKU: {item.sku}</div>
                  <div className="hint">Unit: {money(Number(item.unitPrice || 0), order.currency || 'USD')}</div>
                  <div className="price">{money(Number(item.totalPrice || item.lineTotal || 0), order.currency || 'USD')}</div>
                </article>
              ))}
            </div>
          </article>

          <aside className="detail-pane">
            <h3>Shipping address</h3>
            <p className="hint">{addressLine(order.shippingAddress)}</p>
            <h3>Billing address</h3>
            <p className="hint">{addressLine(order.billingAddress)}</p>
            <h3>Payment details</h3>
            {order.paymentDetails ? (
              <div className="hint">
                <div>Method: {order.paymentDetails.paymentMethod || 'N/A'}</div>
                <div>Last4: {order.paymentDetails.last4Digits || 'N/A'}</div>
                <div>Transaction: {order.paymentDetails.transactionId || 'N/A'}</div>
                <div>Gateway: {order.paymentDetails.gatewayName || 'N/A'}</div>
                <div>Processed: {order.paymentDetails.processedAt || 'N/A'}</div>
              </div>
            ) : (
              <p className="hint">N/A</p>
            )}
            <h3>Tracking</h3>
            {tracking ? (
              <div className="hint">
                <div>Shipment: {tracking.shipmentId || 'N/A'}</div>
                <div>Tracking No: {tracking.trackingNumber || 'N/A'}</div>
                <div>Carrier: {tracking.carrier || 'N/A'}</div>
                <div>Status: {tracking.status || 'N/A'}</div>
                <div>Estimated delivery: {tracking.estimatedDelivery || 'N/A'}</div>
                {Array.isArray(tracking.timeline) && tracking.timeline.length > 0 ? (
                  <div style={{ marginTop: '8px' }}>
                    {tracking.timeline.map((t: any, idx: number) => (
                      <div key={`${t.status}-${idx}`} style={{ marginBottom: '6px' }}>
                        <strong>{t.status}</strong> {t.timestamp ? `(${t.timestamp})` : ''} - {t.description || ''}
                      </div>
                    ))}
                  </div>
                ) : null}
              </div>
            ) : (
              <p className="hint">Tracking not available yet.</p>
            )}
          </aside>
        </section>
      ) : null}
    </div>
  );
}
