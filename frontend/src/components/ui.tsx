import { useEffect, useId, useRef, useState, type ReactNode } from 'react';
import { AlertCircle, ChevronLeft, ChevronRight, LoaderCircle, X, Inbox } from 'lucide-react';
import { ApiError } from '../api';
import type { Pagina, Situacao } from '../types';
import { statusLabel } from '../helpers/format';

export function Loading() { return <div className="empty" role="status"><LoaderCircle className="animate-spin" size={24} /><span>Carregando…</span></div>; }
export function Erro({ error, retry }: { error?: unknown; retry?: () => void }) {
  if (!error) return null;
  return <div className="error" role="alert"><AlertCircle size={18} /><div>
    <p>{error instanceof Error ? error.message : 'Não foi possível concluir a operação.'}</p>
    {error instanceof ApiError && error.problem.campos && <ul>{Object.entries(error.problem.campos).map(([field, message]) => <li key={field}><strong>{field}:</strong> {message}</li>)}</ul>}
    {retry && <button type="button" onClick={retry}>Tentar novamente</button>}
  </div></div>;
}
export function Empty({ text = 'Nenhum registro encontrado.', children }: { text?: string; children?: ReactNode }) {
  return <div className="empty"><Inbox size={30} strokeWidth={1.3} /><strong>{text}</strong>{children}</div>;
}
export function Badge({ value }: { value: boolean | Situacao }) {
  const label = typeof value === 'boolean' ? (value ? 'Ativo' : 'Inativo') : statusLabel[value];
  return <span className={'badge badge-' + String(value).toLowerCase()}><i />{label}</span>;
}
export function Pagination({ data, onChange }: { data: Pagina<unknown>; onChange: (page: number) => void }) {
  return <div className="pagination"><span>{data.totalElementos} registro{data.totalElementos === 1 ? '' : 's'} · Página {data.pagina + 1} de {Math.max(1, data.totalPaginas)}</span><div>
    <button aria-label="Página anterior" disabled={data.pagina === 0} onClick={() => onChange(data.pagina - 1)}><ChevronLeft size={17} /></button>
    <button aria-label="Próxima página" disabled={data.pagina + 1 >= data.totalPaginas} onClick={() => onChange(data.pagina + 1)}><ChevronRight size={17} /></button>
  </div></div>;
}
export function Modal({ title, children, onClose, busy = false }: { title: string; children: ReactNode; onClose: () => void; busy?: boolean }) {
  const ref = useRef<HTMLDialogElement>(null);
  const titleId = useId();
  useEffect(() => {
    const dialog = ref.current!;
    dialog.showModal();
    const old = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    return () => { dialog.close(); document.body.style.overflow = old; };
  }, []);
  return <dialog ref={ref} aria-labelledby={titleId} onCancel={e => { e.preventDefault(); if (!busy) onClose(); }}>
    <div className="modal-heading"><div><span className="eyebrow">PETSHOP</span><h2 id={titleId}>{title}</h2></div>
      <button type="button" className="icon-button" aria-label="Fechar" disabled={busy} onClick={onClose}><X size={20} /></button></div>
    <div className="modal-body">{children}</div>
  </dialog>;
}
export function Confirmar({ title, text, onClose, onConfirm }: { title: string; text: string; onClose: () => void; onConfirm: () => Promise<void> }) {
  const [busy, setBusy] = useState(false); const [error, setError] = useState<unknown>();
  async function confirm() { setBusy(true); setError(undefined); try { await onConfirm(); onClose(); } catch (e) { setError(e); } finally { setBusy(false); } }
  return <Modal title={title} onClose={onClose} busy={busy}><p className="muted">{text}</p><Erro error={error} />
    <div className="form-actions"><button disabled={busy} onClick={onClose}>Voltar</button><button className="danger" disabled={busy} onClick={confirm}>{busy ? 'Aguarde…' : 'Confirmar'}</button></div>
  </Modal>;
}
export function PageHeading({ eyebrow, title, description, children }: { eyebrow: string; title: string; description: string; children?: ReactNode }) {
  return <header className="page-heading"><div><span className="eyebrow">{eyebrow}</span><h1 tabIndex={-1}>{title}</h1><p>{description}</p></div><div>{children}</div></header>;
}
