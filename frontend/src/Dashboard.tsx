import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowUpRight, PawPrint, Users, CalendarDays, Wallet, Plus, RefreshCw, Clock3 } from 'lucide-react';
import { useAuth } from './Auth';
import { useApi } from './hooks/useApi';
import type { Agendamento, Pagina, Resumo } from './types';
import { money, today } from './helpers/format';
import { Erro, Loading, PageHeading, Pagination } from './components/ui';
import { TabelaAgenda } from './Agendamentos';

export default function Dashboard() {
  const { user } = useAuth();
  const summary = useApi<Resumo>('/dashboard/resumo');
  const [pagina, setPagina] = useState(0);
  const agenda = useApi<Pagina<Agendamento>>('/agendamentos?data=' + (summary.data?.data || today()) + '&tamanho=8&pagina=' + pagina);
  const refresh = () => { summary.reload(); agenda.reload(); };
  useEffect(() => { const timer = window.setInterval(() => { summary.reload(); agenda.reload(); }, 60000); return () => clearInterval(timer); }, [summary.reload, agenda.reload]);
  const data = summary.data;
  const total = data ? Object.values(data.agendamentos).reduce((a, b) => a + b, 0) : 0;
  return <><PageHeading eyebrow="VISÃO GERAL" title={'Olá, ' + (user?.nome.split(' ')[0] || 'equipe') + '.'} description="Vamos cuidar de mais um bom dia? Aqui está o seu petshop.">
    <Link className="button primary" to="/agendamentos?novo=1"><Plus size={18} />Novo agendamento</Link></PageHeading>
    <section className="welcome-strip"><div><span className="welcome-icon"><PawPrint size={28} /></span><div><strong>Cada cuidado faz a diferença.</strong><p>Uma rotina organizada para quem cuida com carinho.</p></div></div><span className="today-label"><CalendarDays size={17} />{new Date((data?.data || today()) + 'T12:00:00-03:00').toLocaleDateString('pt-BR', { day: 'numeric', month: 'long', year: 'numeric', timeZone: 'America/Sao_Paulo' })}</span></section>
    <Erro error={summary.error} retry={summary.reload} />
    {summary.loading && !data ? <Loading /> : data && <>
      <div className="kpi-grid">
        <article className="kpi"><div className="kpi-top"><span>Pets ativos</span><PawPrint size={20} /></div><strong>{data.petsAtivos}</strong><small>Amigos sob nossos cuidados</small></article>
        <article className="kpi"><div className="kpi-top"><span>Tutores ativos</span><Users size={20} /></div><strong>{data.tutoresAtivos}</strong><small>Quem confia no seu trabalho</small></article>
        <article className="kpi"><div className="kpi-top"><span>Atendimentos do dia</span><CalendarDays size={20} /></div><strong>{total}</strong><small>{data.agendamentos.CONCLUIDO} concluídos · {data.agendamentos.CANCELADO} cancelados</small></article>
        <article className="kpi kpi-highlight"><div className="kpi-top"><span>Faturamento do dia</span><Wallet size={20} /></div><strong>{money(data.faturamentoDia)}</strong><small>Atendimentos concluídos com início hoje</small></article>
      </div>
      <div className="overview-grid"><section className="panel capacity"><div className="section-heading"><h2><Clock3 size={19} />Ocupação agora</h2><span className="badge badge-true">Tempo real</span></div>
        <div className="capacity-number"><strong>{data.ocupacaoAtual}<small> / {data.capacidadeSimultanea}</small></strong><span>atendimentos simultâneos</span></div>
        <div className="progress" role="progressbar" aria-label="Ocupação da agenda" aria-valuenow={data.ocupacaoAtual} aria-valuemin={0} aria-valuemax={Math.max(data.capacidadeSimultanea, data.ocupacaoAtual)}><div style={{ width: Math.min(100, data.ocupacaoAtual / data.capacidadeSimultanea * 100) + '%' }} /></div>
        <p className="muted">{Math.max(0, data.capacidadeSimultanea - data.ocupacaoAtual)} vaga(s) livre(s) neste instante. Reservas dependem de todo o intervalo.</p>
      </section><section className="panel day-summary"><div className="section-heading"><h2>O dia em números</h2><span className="muted">Situações</span></div>
        <div className="day-counts"><div><i className="status-dot scheduled" /><strong>{data.agendamentos.AGENDADO}</strong><span>Agendados</span></div><div><i className="status-dot done" /><strong>{data.agendamentos.CONCLUIDO}</strong><span>Concluídos</span></div><div><i className="status-dot cancelled" /><strong>{data.agendamentos.CANCELADO}</strong><span>Cancelados</span></div></div>
      </section></div>
    </>}
    <section className="panel"><div className="section-heading"><div><h2>Agenda de hoje</h2><p className="muted">Os encontros que fazem o seu dia.</p></div><div className="flex items-center gap-3"><button className="icon-button" aria-label="Atualizar resumo e agenda" onClick={refresh}><RefreshCw size={17} /></button><Link className="text-link" to="/agendamentos">Ver agenda <ArrowUpRight size={16} /></Link></div></div>
      <Erro error={agenda.error} retry={agenda.reload} />{agenda.loading ? <Loading /> : agenda.data && <><TabelaAgenda rows={agenda.data.conteudo} onUpdated={refresh} /><Pagination data={agenda.data} onChange={setPagina} /></>}
    </section>
  </>;
}
