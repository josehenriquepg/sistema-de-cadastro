import { useState, type FormEvent } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Plus, CalendarDays, CalendarClock, Check, X, RefreshCw } from 'lucide-react';
import { api, json, query } from './api';
import { useApi } from './hooks/useApi';
import type { Agendamento, Pagina, Servico } from './types';
import { dateTime, localInput, money, statusLabel, today, withOffset } from './helpers/format';
import { Badge, Confirmar, Empty, Erro, Loading, Modal, PageHeading, Pagination } from './components/ui';
import { SelectRemoto } from './components/SelectRemoto';

export default function Agendamentos() {
  const [params, setParams] = useSearchParams();
  const [situacao, setSituacao] = useState('');
  const [petId, setPetId] = useState('');
  const [data, setData] = useState('');
  const [pagina, setPagina] = useState(0);
  const [notice, setNotice] = useState('');
  const result = useApi<Pagina<Agendamento>>('/agendamentos?' + query({ situacao, petId, data, pagina, tamanho: 15 }));
  function novo(open: boolean) { const next = new URLSearchParams(params); if (open) next.set('novo', '1'); else next.delete('novo'); setParams(next, { replace: true }); }
  return <><PageHeading eyebrow="ROTINA ORGANIZADA" title="Agendamentos" description="Cada cuidado no seu horário. Acompanhe e organize os atendimentos.">
    <button className="primary" onClick={() => novo(true)}><Plus size={18} />Novo agendamento</button></PageHeading>
    {notice && <div className="notice" role="status">{notice}</div>}
    <section className="panel"><div className="toolbar">
      <label>Data<input type="date" value={data} onChange={e => { setData(e.target.value); setPagina(0); }} /></label>
      <label>Situação<select value={situacao} onChange={e => { setSituacao(e.target.value); setPagina(0); }}><option value="">Todas</option>{Object.entries(statusLabel).map(([key, label]) => <option key={key} value={key}>{label}</option>)}</select></label>
      <SelectRemoto endpoint="/pets" label="Pet" value={petId} onChange={id => { setPetId(id); setPagina(0); }} />
      <button className="icon-button toolbar-refresh" title="Atualizar agenda" aria-label="Atualizar agenda" onClick={result.reload}><RefreshCw size={18} /></button>
      <button className="text-button" onClick={() => { setData(today()); setPagina(0); }}>Hoje</button>
      {(data || petId || situacao) && <button className="text-button" onClick={() => { setData(''); setPetId(''); setSituacao(''); setPagina(0); }}>Limpar filtros</button>}
    </div><Erro error={result.error} retry={result.reload} />
      {result.loading ? <Loading /> : result.data && <><TabelaAgenda rows={result.data.conteudo} onUpdated={() => { result.reload(); setNotice('Agendamento atualizado.'); }} /><Pagination data={result.data} onChange={setPagina} /></>}
    </section>
    {params.get('novo') === '1' && <Agendar onClose={() => novo(false)} onSaved={() => { novo(false); result.reload(); setNotice('Agendamento criado com sucesso.'); }} />}
  </>;
}

export function TabelaAgenda({ rows, onUpdated }: { rows: Agendamento[]; onUpdated: () => void }) {
  const [action, setAction] = useState<{ item: Agendamento; tipo: 'cancelar' | 'concluir' | 'reagendar' }>();
  if (!rows.length) return <Empty text="Nenhum atendimento neste período."><span>Os próximos cuidados vão aparecer aqui.</span></Empty>;
  return <><div className="table-scroll"><table><thead><tr><th>Pet e tutor</th><th>Serviço</th><th>Data e horário</th><th>Valor</th><th>Situação</th><th className="align-right">Ações</th></tr></thead><tbody>
    {rows.map(item => <tr key={item.id}><td><div className="cell-person"><span className="pet-avatar"><CalendarDays size={17} /></span><div><strong>{item.petNome}</strong><small>{item.tutorNome}</small></div></div></td>
      <td><strong>{item.servicoNome}</strong><small>{item.duracaoMinutos} min</small></td><td><strong>{dateTime(item.dataHora)}</strong><small>Até {new Date(item.fim).toLocaleTimeString('pt-BR', { timeZone: 'America/Sao_Paulo', hour: '2-digit', minute: '2-digit' })} · Brasília</small></td>
      <td className="money">{money(item.valorCobrado)}</td><td><Badge value={item.situacao} /></td><td><div className="row-actions">
        {item.situacao === 'AGENDADO' ? <>
          <button className="icon-button" aria-label={'Reagendar ' + item.petNome} title="Reagendar" onClick={() => setAction({ item, tipo: 'reagendar' })}><CalendarClock size={17} /></button>
          <button className="icon-button success-text" aria-label={'Concluir atendimento de ' + item.petNome} title="Concluir" disabled={new Date(item.dataHora).getTime() > Date.now()} onClick={() => setAction({ item, tipo: 'concluir' })}><Check size={18} /></button>
          <button className="icon-button danger-text" aria-label={'Cancelar atendimento de ' + item.petNome} title="Cancelar" onClick={() => setAction({ item, tipo: 'cancelar' })}><X size={17} /></button>
        </> : <span className="muted">—</span>}
      </div></td></tr>)}
  </tbody></table></div>
    {action?.tipo === 'reagendar' && <Reagendar item={action.item} onClose={() => setAction(undefined)} onSaved={() => { setAction(undefined); onUpdated(); }} />}
    {action && action.tipo !== 'reagendar' && <Confirmar title={action.tipo === 'cancelar' ? 'Cancelar atendimento?' : 'Concluir atendimento?'}
      text={action.tipo === 'cancelar' ? 'O horário será liberado e o registro continuará no histórico.' : 'O atendimento será registrado como concluído. Essa ação não pode ser desfeita.'}
      onClose={() => setAction(undefined)} onConfirm={async () => { await api('/agendamentos/' + action.item.id + '/' + action.tipo, json('PATCH')); onUpdated(); }} />}
  </>;
}

function Agendar({ onClose, onSaved }: { onClose: () => void; onSaved: () => void }) {
  const [tutorId, setTutorId] = useState(''); const [petId, setPetId] = useState(''); const [servicoId, setServicoId] = useState('');
  const [busy, setBusy] = useState(false); const [error, setError] = useState<unknown>();
  const servico = useApi<Servico>(servicoId ? '/servicos/' + servicoId : null);
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); const data = new FormData(event.currentTarget);
    const horario = withOffset(String(data.get('dataHora')));
    if (new Date(horario).getTime() <= Date.now()) { setError(new Error('Escolha um horário futuro.')); return; }
    setBusy(true); setError(undefined);
    try { await api('/agendamentos', json('POST', { petId, servicoId, dataHora: horario,
      ...(data.get('valorCobrado') ? { valorCobrado: Number(data.get('valorCobrado')) } : {}) })); onSaved(); }
    catch (e) { setError(e); } finally { setBusy(false); }
  }
  return <Modal title="Novo agendamento" onClose={onClose} busy={busy}><p className="muted">Selecione o tutor para encontrar o pet que será atendido.</p><Erro error={error} />
    <form onSubmit={submit}><fieldset className="form-grid" disabled={busy}>
      <SelectRemoto endpoint="/tutores?ativo=true" label="Tutor" required value={tutorId} onChange={id => { setTutorId(id); setPetId(''); }} />
      <SelectRemoto key={tutorId} endpoint={'/pets?ativo=true&tutorId=' + tutorId} label="Pet" required disabled={!tutorId} value={petId} onChange={setPetId} />
      <div className="span-2"><SelectRemoto endpoint="/servicos?ativo=true" label="Serviço" required value={servicoId} onChange={setServicoId} /></div>
      {servico.data && <div className="service-note span-2"><CalendarClock size={18} />{servico.data.duracaoMinutos} minutos <span>Preço do serviço: <strong>{money(servico.data.preco)}</strong></span></div>}
      <Erro error={servico.error} retry={servico.reload} />
      <label>Data e horário<input type="datetime-local" name="dataHora" required min={localInput(new Date().toISOString())} /><small>Horário de Brasília (UTC−03:00).</small></label>
      <label>Valor cobrado (R$)<input type="number" name="valorCobrado" min="0" max="99999999.99" step="0.01" placeholder={servico.data ? servico.data.preco.toFixed(2) : 'Opcional'} /><small>Em branco, usa o preço do serviço.</small></label>
      <div className="form-actions span-2"><button type="button" onClick={onClose}>Voltar</button><button className="primary" disabled={!petId || !servicoId || !tutorId} type="submit">{busy ? 'Agendando…' : 'Confirmar agendamento'}</button></div>
    </fieldset></form>
  </Modal>;
}
function Reagendar({ item, onClose, onSaved }: { item: Agendamento; onClose: () => void; onSaved: () => void }) {
  const [busy, setBusy] = useState(false); const [error, setError] = useState<unknown>();
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); const dataHora = withOffset(String(new FormData(event.currentTarget).get('dataHora')));
    if (new Date(dataHora).getTime() <= Date.now()) { setError(new Error('Escolha um horário futuro.')); return; }
    setBusy(true); setError(undefined);
    try { await api('/agendamentos/' + item.id + '/reagendar', json('PATCH', { dataHora })); onSaved(); }
    catch (e) { setError(e); } finally { setBusy(false); }
  }
  return <Modal title={'Reagendar · ' + item.petNome} onClose={onClose} busy={busy}><p className="muted">O valor de {money(item.valorCobrado)} e a duração de {item.duracaoMinutos} minutos serão preservados.</p><Erro error={error} />
    <form onSubmit={submit}><fieldset disabled={busy}><label>Novo horário<input type="datetime-local" name="dataHora" required defaultValue={localInput(item.dataHora)} min={localInput(new Date().toISOString())} /><small>Horário de Brasília (UTC−03:00).</small></label>
      <div className="form-actions"><button type="button" onClick={onClose}>Voltar</button><button className="primary" type="submit">{busy ? 'Salvando…' : 'Reagendar'}</button></div></fieldset></form>
  </Modal>;
}
