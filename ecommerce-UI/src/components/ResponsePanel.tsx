import type { ReactNode } from 'react';

type Props = {
  title: string;
  payload: unknown;
  note?: ReactNode;
};

export function ResponsePanel({ title, payload, note }: Props) {
  return (
    <section className="panel response-panel">
      <h3>{title}</h3>
      {note ? <div className="note">{note}</div> : null}
      <pre>{JSON.stringify(payload, null, 2)}</pre>
    </section>
  );
}
