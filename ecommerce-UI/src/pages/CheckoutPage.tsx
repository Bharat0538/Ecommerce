import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { services } from '../api/services';
import { useAppStore } from '../store/useAppStore';

type Address = {
  addressId: string;
  fullName: string;
  phoneNumber: string;
  addressLine1: string;
  addressLine2?: string;
  city: string;
  state: string;
  postalCode: string;
  country: string;
};

type CartDto = {
  cartId: string;
  items: Array<{ productName: string; quantity: number; lineTotal: number }>;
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

export function CheckoutPage() {
  const navigate = useNavigate();
  const { token, context, setContext } = useAppStore();

  const [addresses, setAddresses] = useState<Address[]>([]);
  const [cart, setCart] = useState<CartDto | null>(null);
  const [session, setSession] = useState<any>(null);
  const [calc, setCalc] = useState<any>(null);
  const [selectedAddressId, setSelectedAddressId] = useState(context.selectedAddressId);
  const [couponCode, setCouponCode] = useState('SAVE10');
  const [shippingMethodId, setShippingMethodId] = useState('STANDARD');
  const [paymentMethod, setPaymentMethod] = useState('CREDIT_CARD');
  const [cardToken, setCardToken] = useState('OK-TOKEN');
  const [message, setMessage] = useState('');
  const [loading, setLoading] = useState(true);
  const [placing, setPlacing] = useState(false);
  const [showPaymentModal, setShowPaymentModal] = useState(false);

  const [newAddress, setNewAddress] = useState({
    fullName: '',
    phoneNumber: '',
    addressLine1: '',
    addressLine2: '',
    city: '',
    state: '',
    postalCode: '',
    country: 'USA',
  });

  async function loadAll() {
    setLoading(true);
    const [addrRes, cartRes, initRes] = await Promise.all([
      services.user.addresses(),
      services.cart.get(),
      services.checkout.initiate(),
    ]);

    const list = Array.isArray(addrRes) ? (addrRes as Address[]) : [];
    setAddresses(list);

    if (!selectedAddressId && list.length > 0) {
      setSelectedAddressId(list[0].addressId);
      setContext({ selectedAddressId: list[0].addressId });
    }

    if ((cartRes as any)?.cartId) {
      const cartDto = cartRes as CartDto;
      if (!cartDto.items?.length) {
        setLoading(false);
        navigate('/cart');
        return;
      }
      setCart(cartDto);
    } else {
      setCart(null);
      setLoading(false);
      navigate('/cart');
      return;
    }

    if ((initRes as any)?.sessionId) {
      setSession(initRes);
      const defaultShipping = (initRes as any)?.availableShippingMethods?.[0]?.methodId;
      if (defaultShipping) setShippingMethodId(defaultShipping);
      const defaultPayment = (initRes as any)?.availablePaymentMethods?.[0];
      if (defaultPayment) setPaymentMethod(defaultPayment);
    } else {
      setSession(null);
      if (!message) setMessage((initRes as any)?.message || 'Checkout initiation failed');
    }

    setLoading(false);
  }

  useEffect(() => {
    if (!token) {
      setLoading(false);
      return;
    }
    void loadAll();
  }, [token]);

  async function addAddress() {
    const payload = {
      addressType: 'SHIPPING',
      isDefault: addresses.length === 0,
      ...newAddress,
      landmark: '',
    };
    const res = await services.user.addAddress(payload);
    if ((res as any)?.addressId) {
      setNewAddress({
        fullName: '',
        phoneNumber: '',
        addressLine1: '',
        addressLine2: '',
        city: '',
        state: '',
        postalCode: '',
        country: 'USA',
      });
      await loadAll();
      setMessage('Address saved. Continue checkout.');
    } else {
      setMessage((res as any)?.message || 'Failed to add address');
    }
  }

  async function calculate() {
    if (!selectedAddressId) {
      setMessage('Select or add an address first.');
      return;
    }

    const res = await services.checkout.calculate({
      shippingAddressId: selectedAddressId,
      shippingMethodId,
      couponCode,
    });

    if ((res as any)?.totalAmount !== undefined) {
      setCalc(res);
      setMessage('Total calculated');
    } else {
      setMessage((res as any)?.message || 'Failed to calculate');
    }
  }

  async function placeOrder() {
    if (!selectedAddressId) {
      setMessage('Address is required before placing order.');
      return;
    }
    if (!paymentMethod) {
      setMessage('Select a payment method before placing order.');
      return;
    }
    const tokenRequired = paymentMethod !== 'COD';
    if (tokenRequired && !cardToken.trim()) {
      setMessage('Payment token is required for selected payment method.');
      return;
    }

    setPlacing(true);
    setShowPaymentModal(false);
    const res = await services.checkout.placeOrder({
      shippingAddressId: selectedAddressId,
      billingAddressId: selectedAddressId,
      sameAsShipping: true,
      shippingMethodId,
      paymentMethod,
      paymentDetails: tokenRequired ? { cardToken, token: cardToken, saveCard: false } : { mode: 'COD' },
      couponCode,
      specialInstructions: 'frontend checkout flow',
    });

    if ((res as any)?.orderId) {
      setContext({
        orderId: (res as any).orderId,
        checkoutTotal: Number((res as any).totalAmount || calc?.totalAmount || cart?.subtotal || 0),
        selectedAddressId,
      });
      navigate('/orders');
    } else {
      setMessage((res as any)?.message || 'Place order failed');
    }
    setPlacing(false);
  }

  function openPaymentPopup() {
    if (!selectedAddressId) {
      setMessage('Address is required before placing order.');
      return;
    }
    if (!paymentMethod) {
      setMessage('Select a payment method before placing order.');
      return;
    }
    const tokenRequired = paymentMethod !== 'COD';
    if (tokenRequired && !cardToken.trim()) {
      setMessage('Payment token is required for selected payment method.');
      return;
    }
    setShowPaymentModal(true);
  }

  const hasAddress = addresses.length > 0;
  const canPlace = useMemo(() => Boolean(selectedAddressId && cart && cart.items.length > 0 && hasAddress && paymentMethod), [selectedAddressId, cart, hasAddress, paymentMethod]);

  if (!token) {
    return (
      <div className="page">
        <div className="empty-state">
          Please sign in before checkout.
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
        <h2>Checkout</h2>
        <div className="actions-row">
          <button className="ghost" type="button" onClick={() => navigate('/cart')}>Back to cart</button>
        </div>
      </section>

      {loading ? <div className="empty-state">Preparing checkout...</div> : null}

      {!loading ? (
        <section className="checkout-grid">
          <article className="panel-lite">
            <h3>1. Shipping address</h3>
            {addresses.length > 0 ? (
              <div className="address-list">
                {addresses.map((a) => (
                  <label key={a.addressId} className="address-row">
                    <input
                      type="radio"
                      checked={selectedAddressId === a.addressId}
                      onChange={() => {
                        setSelectedAddressId(a.addressId);
                        setContext({ selectedAddressId: a.addressId });
                      }}
                    />
                    <span>{a.fullName}, {a.addressLine1}, {a.city}, {a.state} {a.postalCode}, {a.country}</span>
                  </label>
                ))}
              </div>
            ) : (
              <p className="hint">No address found. Add one to continue.</p>
            )}

            <div className="address-form">
              <h4>Add new address</h4>
              <div className="grid-2">
                <input placeholder="Full name" value={newAddress.fullName} onChange={(e) => setNewAddress((p) => ({ ...p, fullName: e.target.value }))} />
                <input placeholder="Phone" value={newAddress.phoneNumber} onChange={(e) => setNewAddress((p) => ({ ...p, phoneNumber: e.target.value }))} />
                <input placeholder="Address line 1" value={newAddress.addressLine1} onChange={(e) => setNewAddress((p) => ({ ...p, addressLine1: e.target.value }))} />
                <input placeholder="Address line 2" value={newAddress.addressLine2} onChange={(e) => setNewAddress((p) => ({ ...p, addressLine2: e.target.value }))} />
                <input placeholder="City" value={newAddress.city} onChange={(e) => setNewAddress((p) => ({ ...p, city: e.target.value }))} />
                <input placeholder="State" value={newAddress.state} onChange={(e) => setNewAddress((p) => ({ ...p, state: e.target.value }))} />
                <input placeholder="Postal code" value={newAddress.postalCode} onChange={(e) => setNewAddress((p) => ({ ...p, postalCode: e.target.value }))} />
                <input placeholder="Country" value={newAddress.country} onChange={(e) => setNewAddress((p) => ({ ...p, country: e.target.value }))} />
              </div>
              <button type="button" className="ghost" onClick={addAddress}>Save address</button>
            </div>
          </article>

          <article className="panel-lite">
            <h3>2. Delivery and payment</h3>
            <label>
              Shipping method
              <select value={shippingMethodId} onChange={(e) => setShippingMethodId(e.target.value)}>
                {session?.availableShippingMethods?.map((m: any) => (
                  <option key={m.methodId} value={m.methodId}>{m.name} ({money(Number(m.cost || 0), 'USD')})</option>
                ))}
                {!session?.availableShippingMethods?.length ? <option value="STANDARD">STANDARD</option> : null}
              </select>
            </label>
            <label>
              Payment method
              <select value={paymentMethod} onChange={(e) => setPaymentMethod(e.target.value)}>
                {session?.availablePaymentMethods?.map((pm: string) => (
                  <option key={pm} value={pm}>{pm.replaceAll('_', ' ')}</option>
                ))}
                {!session?.availablePaymentMethods?.length ? <option value="CREDIT_CARD">CREDIT CARD</option> : null}
              </select>
            </label>
            <label>
              Coupon code
              <input value={couponCode} onChange={(e) => setCouponCode(e.target.value)} placeholder="Optional" />
            </label>
            {paymentMethod !== 'COD' ? (
              <label>
                Payment token
                <input value={cardToken} onChange={(e) => setCardToken(e.target.value)} placeholder="Use FAIL for negative payment" />
              </label>
            ) : (
              <p className="hint">Cash on Delivery selected. Payment will be collected at delivery.</p>
            )}
            <div className="actions-row">
              <button className="ghost" type="button" onClick={calculate}>Calculate total</button>
            </div>
          </article>

          <aside className="summary-card">
            <h3>3. Confirm order</h3>
            <div><span>Items</span><strong>{cart?.totalItems || 0}</strong></div>
            <div><span>Subtotal</span><strong>{money(cart?.subtotal || 0, cart?.currency || 'USD')}</strong></div>
            {calc ? (
              <>
                <div><span>Shipping</span><strong>{money(Number(calc.shippingCost || 0), calc.currency || 'USD')}</strong></div>
                <div><span>Tax</span><strong>{money(Number(calc.taxAmount || 0), calc.currency || 'USD')}</strong></div>
                <div><span>Discount</span><strong>-{money(Number(calc.discountAmount || 0), calc.currency || 'USD')}</strong></div>
                <div className="grand"><span>Total</span><strong>{money(Number(calc.totalAmount || 0), calc.currency || 'USD')}</strong></div>
              </>
            ) : null}
            <button type="button" onClick={openPaymentPopup} disabled={!canPlace || placing}>
              {placing ? 'Placing order...' : 'Proceed to payment'}
            </button>
            {!hasAddress ? <p className="hint">Add address before placing order.</p> : null}
            {message ? <p className="hint">{message}</p> : null}
          </aside>
        </section>
      ) : null}

      {showPaymentModal ? (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(8, 12, 24, 0.55)', display: 'grid', placeItems: 'center', zIndex: 1000 }}>
          <div className="panel-lite" style={{ width: 'min(560px, 92vw)' }}>
            <h3>Confirm payment</h3>
            <p className="hint">Method: <strong>{paymentMethod.replaceAll('_', ' ')}</strong></p>
            <p className="hint">Amount: <strong>{money(Number(calc?.totalAmount || cart?.subtotal || 0), calc?.currency || cart?.currency || 'USD')}</strong></p>
            <p className="hint">
              {paymentMethod === 'COD'
                ? 'Cash on Delivery selected.'
                : `Token: ${cardToken || 'N/A'}`}
            </p>
            <div className="actions-row">
              <button className="ghost" type="button" onClick={() => setShowPaymentModal(false)} disabled={placing}>Back</button>
              <button type="button" onClick={placeOrder} disabled={placing}>{placing ? 'Processing...' : 'Pay and place order'}</button>
            </div>
          </div>
        </div>
      ) : null}
    </div>
  );
}
