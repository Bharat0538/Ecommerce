import { useState } from 'react';
import { services } from '../api/services';
import { useAppStore } from '../store/useAppStore';
import { ResponsePanel } from '../components/ResponsePanel';

export function InventoryPage() {
  const { email, context, setContext } = useAppStore();
  const [resp, setResp] = useState<unknown>({});

  async function reserve() {
    const res = await services.inventory.reserve({
      items: [{ productId: 'prod-ui-1', quantity: 2 }],
      userId: email,
      orderId: context.orderId || 'ord-ui-seed',
      expiresInMinutes: 10,
    });
    setContext({ reservationId: (res as any).reservationId || '' });
    setResp(res);
  }

  return (
    <div className="page">
      <h2>Inventory</h2>
      <section className="panel">
        <div className="context-line">reservationId: <code>{context.reservationId || '(empty)'}</code></div>
        <div className="actions">
          <button onClick={async () => setResp(await services.inventory.upsert({ productId: 'prod-ui-1', sku: 'SKU-UI-1', warehouseId: 'wh-1', totalStock: 100, availableStock: 95, soldStock: 5 }))}>Upsert Stock</button>
          <button onClick={async () => setResp(await services.inventory.get('prod-ui-1'))}>Get Inventory</button>
          <button onClick={async () => setResp(await services.inventory.check({ items: [{ productId: 'prod-ui-1', quantity: 2 }] }))}>Check Availability</button>
          <button onClick={reserve}>Reserve</button>
          <button onClick={async () => setResp(await services.inventory.release({ reservationId: context.reservationId, reason: 'ui release' }))} disabled={!context.reservationId}>Release</button>
        </div>
      </section>
      <ResponsePanel title="Inventory Response" payload={resp} />
    </div>
  );
}
