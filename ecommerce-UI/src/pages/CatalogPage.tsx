import { useState } from 'react';
import { services } from '../api/services';
import { ResponsePanel } from '../components/ResponsePanel';

export function CatalogPage() {
  const [resp, setResp] = useState<unknown>({});
  const [query, setQuery] = useState('tv');

  return (
    <div className="page">
      <h2>Catalog Debug</h2>
      <section className="panel-lite">
        <div className="actions-row">
          <button onClick={async () => setResp(await services.catalog.products())}>List Products</button>
          <button onClick={async () => setResp(await services.catalog.search(query))}>Search</button>
          <button onClick={async () => setResp(await services.catalog.categories())}>Categories</button>
        </div>
        <input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search query" />
      </section>
      <ResponsePanel title="Catalog Response" payload={resp} />
    </div>
  );
}
