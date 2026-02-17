import { useState } from 'react';
import { services } from '../api/services';
import { useAppStore } from '../store/useAppStore';
import { ResponsePanel } from '../components/ResponsePanel';

export function PaymentsPage() {
  const { context, setContext } = useAppStore();
  const [resp, setResp] = useState<unknown>({});

  async function processPayment() {
    const res = await services.payment.process({
      orderId: context.orderId,
      amount: 898.59,
      currency: 'USD',
      paymentMethod: 'CREDIT_CARD',
      paymentDetails: { cardToken: 'OK-TOKEN' },
    });
    setContext({ transactionId: (res as any).transactionId || '' });
    setResp(res);
  }

  async function createRefund() {
    const res = await services.payment.refund({
      orderId: context.orderId,
      transactionId: context.transactionId,
      refundAmount: 100,
      reason: 'CUSTOMER_REQUEST',
      notes: 'ui-refund',
    });
    setContext({ refundId: (res as any).refundId || '' });
    setResp(res);
  }

  return (
    <div className="page">
      <h2>Payments</h2>
      <section className="panel">
        <div className="context-line">orderId: <code>{context.orderId || '(empty)'}</code></div>
        <div className="context-line">transactionId: <code>{context.transactionId || '(empty)'}</code></div>
        <div className="context-line">refundId: <code>{context.refundId || '(empty)'}</code></div>
        <div className="actions">
          <button onClick={processPayment} disabled={!context.orderId}>Process</button>
          <button onClick={async () => setResp(await services.payment.transaction(context.transactionId))} disabled={!context.transactionId}>Get Transaction</button>
          <button onClick={createRefund} disabled={!context.orderId || !context.transactionId}>Refund</button>
          <button onClick={async () => setResp(await services.payment.getRefund(context.refundId))} disabled={!context.refundId}>Get Refund</button>
        </div>
      </section>
      <ResponsePanel title="Payment Response" payload={resp} />
    </div>
  );
}
