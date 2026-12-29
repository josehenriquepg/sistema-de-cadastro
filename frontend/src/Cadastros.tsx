import { useState, type FormEvent } from 'react';
import { Plus, Eye, Pencil, Archive, PawPrint, Users, Scissors, ShieldCheck, RefreshCw } from 'lucide-react';
import { useAuth } from './Auth';
import { api, json, query } from './api';
import { useApi } from './hooks/useApi';
import type { Pagina } from './types';
import { money, today } from './helpers/format';
import { Badge, Confirmar, Empty, Erro, Loading, Modal, PageHeading, Pagination } from './components/ui';
import { SelectRemoto } from './components/SelectRemoto';

type Tipo = 'tutores' | 'pets' | 'servicos' | 'usuarios';
type Registro = Record<string, unknown> & { id: string; nome: string; ativo: boolean };
const config = {
  tutores: { title: 'Tutores', singular: 'tutor', icon: Users, description: 'Pessoas que confiam seus melhores amigos a você.' },
  pets: { title: 'Pets', singular: 'pet', icon: PawPrint, description: 'Uma ficha para cada amigo. Cuidados, detalhes e muito carinho.' },
  servicos: { title: 'Serviços', singular: 'serviço', icon: Scissors, description: 'Organize os cuidados, preços e tempos de atendimento.' },
  usuarios: { title: 'Usuários', singular: 'usuário', icon: ShieldCheck, description: 'Gerencie a equipe e as permissões de acesso ao petshop.' },
};
const fieldNames: Record<string, string> = { nome: 'Nome', telefone: 'Telefone', email: 'E-mail', endereco: 'Endereço', especie: 'Espécie',
  raca: 'Raça', dataNascimento: 'Data de nascimento', peso: 'Peso (kg)', observacoes: 'Observações', tutorNome: 'Tutor',
  preco: 'Preço', duracaoMinutos: 'Duração (min)', perfil: 'Perfil' };
const texto = (row: Registro | undefined, key: string) => row?.[key] == null ? '' : String(row[key]);
export default function Cadastros({ tipo }: { tipo: Tipo }) {
  const { user, clear } = useAuth();
  const c = config[tipo]; const Icon = c.icon;
  const [ativo, setAtivo] = useState('true'); const [tutorId, setTutorId] = useState('');
  const [pagina, setPagina] = useState(0); const [edit, setEdit] = useState<Registro | null>();
  const [view, setView] = useState<Registro>(); const [disable, setDisable] = useState<Registro>();
  const [notice, setNotice] = useState('');
  const result = useApi<Pagina<Registro>>('/' + tipo + '?' + query({ pagina, tamanho: 15, ativo: tipo === 'usuarios' ? undefined : ativo, tutorId: tipo === 'pets' ? tutorId : undefined }));
  function updated(message: string) { setPagina(0); result.reload(); setNotice(message); }
  return <><PageHeading eyebrow={tipo === 'usuarios' || tipo === 'servicos' ? 'ADMINISTRAÇÃO' : 'QUEM FAZ PARTE'} title={c.title} description={c.description}>
    <button className="primary" onClick={() => setEdit(null)}><Plus size={18} />Novo {c.singular}</button></PageHeading>
    {notice && <div className="notice" role="status">{notice}</div>}
    <section className="panel"><div className="toolbar">
      <div className="list-title"><Icon size={21} /><h2>{c.title} cadastrados</h2></div>
      {tipo !== 'usuarios' && <label>Situação<select value={ativo} onChange={e => { setAtivo(e.target.value); setPagina(0); }}><option value="true">Ativos</option><option value="false">Inativos</option><option value="">Todos</option></select></label>}
      {tipo === 'pets' && <SelectRemoto endpoint="/tutores" label="Tutor" value={tutorId} onChange={id => { setTutorId(id); setPagina(0); }} />}
      <button className="icon-button toolbar-refresh" aria-label="Atualizar lista" onClick={result.reload}><RefreshCw size={17} /></button>
    </div><Erro error={result.error} retry={result.reload} />
    {result.loading ? <Loading /> : result.data && <>
      {!result.data.conteudo.length ? <Empty text={'Nenhum ' + c.singular + ' encontrado.'}><button className="text-button" onClick={() => setEdit(null)}>Cadastrar {c.singular}</button></Empty> :
        <div className="table-scroll"><table><thead><tr><th>Nome</th>
          {tipo === 'tutores' && <><th>Contato</th><th>Endereço</th></>}
          {tipo === 'pets' && <><th>Espécie e raça</th><th>Tutor</th></>}
          {tipo === 'servicos' && <><th>Preço</th><th>Duração</th></>}
          {tipo === 'usuarios' && <><th>E-mail</th><th>Perfil</th></>}
          <th>Situação</th><th className="align-right">Ações</th></tr></thead><tbody>
          {result.data.conteudo.map(row => <tr key={row.id}><td><div className="cell-person"><span className="pet-avatar"><Icon size={18} /></span><button className="cell-link" onClick={() => setView(row)}>{row.nome}</button></div></td>
            {tipo === 'tutores' && <><td><strong>{texto(row, 'telefone')}</strong><small>{texto(row, 'email')}</small></td><td className="wrap-cell">{texto(row, 'endereco')}</td></>}
            {tipo === 'pets' && <><td><strong>{texto(row, 'especie')}</strong><small>{texto(row, 'raca') || 'Raça não informada'}</small></td><td>{texto(row, 'tutorNome') || 'Tutor vinculado'}</td></>}
            {tipo === 'servicos' && <><td className="money">{money(Number(row.preco))}</td><td>{texto(row, 'duracaoMinutos')} minutos</td></>}
            {tipo === 'usuarios' && <><td>{texto(row, 'email')}</td><td>{row.perfil === 'ADMIN' ? 'Administrador' : 'Atendente'}</td></>}
            <td><Badge value={row.ativo} /></td><td><div className="row-actions">
              <button className="icon-button" aria-label={'Ver ' + row.nome} title="Ver detalhes" onClick={() => setView(row)}><Eye size={17} /></button>
              <button className="icon-button" aria-label={'Editar ' + row.nome} title="Editar" onClick={() => setEdit(row)}><Pencil size={16} /></button>
              {row.ativo && !(tipo === 'usuarios' && row.id === user?.id) && <button className="icon-button danger-text" aria-label={'Desativar ' + row.nome} title="Desativar" onClick={() => setDisable(row)}><Archive size={17} /></button>}
            </div></td></tr>)}
          </tbody></table></div>}
      <Pagination data={result.data} onChange={setPagina} />
    </>}
    </section>
    {edit !== undefined && <Formulario key={edit?.id || 'novo'} tipo={tipo} row={edit || undefined} initialTutor={tutorId}
      onClose={() => setEdit(undefined)} onSaved={() => {
        const propriaConta = tipo === 'usuarios' && edit?.id === user?.id;
        setEdit(undefined); updated('Cadastro salvo com sucesso.');
        if (propriaConta) clear('Seu cadastro foi atualizado. Entre novamente.');
      }} />}
    {view && <Modal title={view.nome} onClose={() => setView(undefined)}><dl className="details-grid">
      {Object.entries(fieldNames).filter(([key]) => key in view).map(([key, label]) => <div key={key} className={key === 'observacoes' || key === 'endereco' ? 'span-2' : ''}><dt>{label}</dt><dd>{key === 'preco' ? money(Number(view[key])) : texto(view, key) || 'Não informado'}</dd></div>)}
      <div><dt>Situação</dt><dd><Badge value={view.ativo} /></dd></div><div className="span-2"><dt>Identificador</dt><dd className="uuid">{view.id}</dd></div>
    </dl><div className="form-actions"><button onClick={() => setView(undefined)}>Fechar</button><button className="primary" onClick={() => { setEdit(view); setView(undefined); }}>Editar cadastro</button></div></Modal>}
    {disable && <Confirmar title={'Desativar ' + disable.nome + '?'} text="O cadastro ficará inativo. O histórico e os vínculos existentes serão preservados."
      onClose={() => setDisable(undefined)} onConfirm={async () => { await api('/' + tipo + '/' + disable.id + '/desativar', json('PATCH')); updated('Cadastro desativado.'); }} />}
  </>;
}

function Formulario({ tipo, row, initialTutor, onClose, onSaved }: { tipo: Tipo; row?: Registro; initialTutor: string; onClose: () => void; onSaved: () => void }) {
  const { user } = useAuth();
  const [tutorId, setTutorId] = useState(texto(row, 'tutorId') || initialTutor);
  const [busy, setBusy] = useState(false); const [error, setError] = useState<unknown>();
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); const form = new FormData(event.currentTarget);
    const value = (key: string) => String(form.get(key) || '');
    let body: Record<string, unknown> = { nome: value('nome') };
    if (tipo === 'tutores') body = { ...body, telefone: value('telefone'), email: value('email'), endereco: value('endereco') };
    if (tipo === 'pets') body = { ...body, especie: value('especie'), raca: value('raca') || null, dataNascimento: value('dataNascimento') || null,
      peso: value('peso') ? Number(value('peso')) : null, observacoes: value('observacoes') || null, tutorId };
    if (tipo === 'servicos') body = { ...body, preco: Number(value('preco')), duracaoMinutos: Number(value('duracaoMinutos')) };
    if (tipo === 'usuarios') body = { ...body, email: value('email'), perfil: value('perfil') || row?.perfil,
      ...(!row ? { senha: value('senha') } : {}) };
    setBusy(true); setError(undefined);
    try { await api('/' + tipo + (row ? '/' + row.id : ''), json(row ? 'PUT' : 'POST', body)); onSaved(); }
    catch (e) { setError(e); } finally { setBusy(false); }
  }
  return <Modal title={(row ? 'Editar ' : 'Novo ') + config[tipo].singular} onClose={onClose} busy={busy}>
    <p className="muted">Campos com * são obrigatórios.</p><Erro error={error} />
    <form onSubmit={submit}><fieldset className="form-grid" disabled={busy}>
      <label className="span-2">Nome *<input name="nome" required maxLength={120} defaultValue={row?.nome} autoFocus /></label>
      {tipo === 'tutores' && <>
        <label>Telefone *<input type="tel" name="telefone" required maxLength={30} defaultValue={texto(row, 'telefone')} placeholder="(11) 99999-9999" /></label>
        <label>E-mail *<input type="email" name="email" required maxLength={254} defaultValue={texto(row, 'email')} /></label>
        <label className="span-2">Endereço *<textarea name="endereco" required maxLength={500} defaultValue={texto(row, 'endereco')} rows={2} /></label>
      </>}
      {tipo === 'pets' && <>
        <label>Espécie *<input name="especie" required maxLength={60} defaultValue={texto(row, 'especie')} placeholder="Ex.: cão, gato" /></label>
        <label>Raça<input name="raca" maxLength={120} defaultValue={texto(row, 'raca')} placeholder="Ex.: sem raça definida" /></label>
        <label>Data de nascimento<input type="date" name="dataNascimento" max={today()} defaultValue={texto(row, 'dataNascimento')} /></label>
        <label>Peso (kg)<input type="number" name="peso" min="0.001" max="99999.999" step="0.001" defaultValue={texto(row, 'peso')} /></label>
        <div className="span-2"><SelectRemoto endpoint="/tutores?ativo=true" required label="Tutor" value={tutorId} onChange={setTutorId} selectedLabel={texto(row, 'tutorNome')} /></div>
        <label className="span-2">Observações<textarea name="observacoes" maxLength={2000} rows={3} defaultValue={texto(row, 'observacoes')} placeholder="Alergias, temperamento e cuidados especiais…" /></label>
      </>}
      {tipo === 'servicos' && <>
        <label>Preço (R$) *<input type="number" name="preco" required min="0" max="99999999.99" step="0.01" defaultValue={texto(row, 'preco')} /></label>
        <label>Duração (minutos) *<input type="number" name="duracaoMinutos" required min="1" max="1440" step="1" defaultValue={texto(row, 'duracaoMinutos')} /></label>
        {row && <p className="muted span-2">Agendamentos existentes mantêm o valor e a duração contratados.</p>}
      </>}
      {tipo === 'usuarios' && <>
        <label>E-mail *<input type="email" name="email" required maxLength={254} defaultValue={texto(row, 'email')} autoComplete="off" /></label>
        <label>Perfil *<select name="perfil" defaultValue={texto(row, 'perfil') || 'ATENDENTE'} disabled={row?.id === user?.id}><option value="ATENDENTE">Atendente</option><option value="ADMIN">Administrador</option></select></label>
        {!row && <label className="span-2">Senha inicial *<input name="senha" type="password" required minLength={12} maxLength={128} autoComplete="new-password" /><small>De 12 a 128 caracteres. O usuário poderá alterá-la na própria conta.</small></label>}
        {row && <p className="muted span-2">Salvar as alterações encerra os acessos atuais deste usuário.</p>}
      </>}
      <div className="form-actions span-2"><button type="button" onClick={onClose}>Voltar</button><button type="submit" className="primary" disabled={tipo === 'pets' && !tutorId}>{busy ? 'Salvando…' : row ? 'Salvar alterações' : 'Cadastrar ' + config[tipo].singular}</button></div>
    </fieldset></form>
  </Modal>;
}
