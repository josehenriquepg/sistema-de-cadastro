import { useEffect, useId, useState } from 'react';
import { api } from '../api';
import type { Pagina } from '../types';
import { Erro } from './ui';

interface Option { id: string; nome: string; ativo?: boolean }
export function SelectRemoto({ endpoint, value, onChange, label, required = false, disabled = false, selectedLabel }: {
  endpoint: string; value: string; onChange: (id: string) => void; label: string; required?: boolean; disabled?: boolean; selectedLabel?: string;
}) {
  const id = useId();
  const [items, setItems] = useState<Option[]>([]);
  const [page, setPage] = useState(0);
  const [more, setMore] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<unknown>();
  const [retry, setRetry] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    if (disabled) return () => controller.abort();
    setLoading(true); setError(undefined);
    api<Pagina<Option>>(endpoint + (endpoint.includes('?') ? '&' : '?') + 'tamanho=50&pagina=' + page, { signal: controller.signal })
      .then(result => { if (!controller.signal.aborted) {
        setItems(old => page === 0 ? result.conteudo : [...old, ...result.conteudo.filter(v => !old.some(o => o.id === v.id))]);
        setMore(result.pagina + 1 < result.totalPaginas);
      } })
      .catch(e => { if (!controller.signal.aborted) setError(e); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [endpoint, page, disabled, retry]);
  return <div className="field"><label htmlFor={id}>{label}{required && <span className="required"> *</span>}</label>
    <select id={id} value={value} required={required} disabled={disabled || (loading && items.length === 0)} onChange={e => onChange(e.target.value)}>
      <option value="">{loading ? 'Carregando…' : required ? 'Selecione' : 'Todos'}</option>
      {value && !items.some(i => i.id === value) && <option value={value}>{selectedLabel || 'Cadastro vinculado'} · atual</option>}
      {items.map(item => <option value={item.id} key={item.id}>{item.nome}{item.ativo === false ? ' (inativo)' : ''}</option>)}
    </select>
    {more && <button type="button" className="text-button" disabled={loading} onClick={() => setPage(n => n + 1)}>Carregar mais opções</button>}
    <Erro error={error} retry={() => setRetry(n => n + 1)} />
  </div>;
}
