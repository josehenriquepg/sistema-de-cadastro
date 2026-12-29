import { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation } from 'react-router-dom';
import { PawPrint, LayoutDashboard, CalendarDays, Users, Scissors, ShieldCheck, LogOut, Settings, Menu, X, ChevronRight } from 'lucide-react';
import { useAuth } from '../Auth';
import { Erro } from './ui';

const links = [
  { path: '/', label: 'Visão geral', icon: LayoutDashboard },
  { path: '/agendamentos', label: 'Agendamentos', icon: CalendarDays },
  { path: '/tutores', label: 'Tutores', icon: Users },
  { path: '/pets', label: 'Pets', icon: PawPrint },
  { path: '/servicos', label: 'Serviços', icon: Scissors, admin: true },
  { path: '/usuarios', label: 'Usuários', icon: ShieldCheck, admin: true },
];
export default function Layout() {
  const { user, logout } = useAuth();
  const [open, setOpen] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<unknown>();
  const location = useLocation();
  useEffect(() => { setOpen(false); window.scrollTo(0, 0); }, [location.pathname]);
  async function sair() { setBusy(true); setError(undefined); try { await logout(); } catch (e) { setError(e); } finally { setBusy(false); } }
  return <div className="workspace">
    <a className="skip-link" href="#main">Ir para o conteúdo</a>
    {open && <button className="drawer-backdrop" aria-label="Fechar menu" onClick={() => setOpen(false)} />}
    <aside className={'sidebar ' + (open ? 'is-open' : '')}>
      <NavLink to="/" className="brand"><span className="brand-icon"><PawPrint size={24} /></span><span>petshop<small>GESTÃO & CUIDADO</small></span></NavLink>
      <div className="nav-caption">SEU ESPAÇO DE TRABALHO</div>
      <nav aria-label="Navegação principal">{links.filter(l => !l.admin || user?.perfil === 'ADMIN').map(({ path, label, icon: Icon }) =>
        <NavLink end={path === '/'} to={path} key={path}><Icon size={19} /><span>{label}</span><ChevronRight className="nav-arrow" size={15} /></NavLink>)}</nav>
      <div className="sidebar-note"><PawPrint size={25} strokeWidth={1.4} /><p>Organização para você.<br /><strong>Mais cuidado para eles.</strong></p></div>
      <div className="sidebar-bottom">
        <NavLink to="/perfil" className="user-card"><span className="avatar">{user?.nome[0]?.toLocaleUpperCase('pt-BR')}</span><span><strong>{user?.nome}</strong><small>{user?.perfil === 'ADMIN' ? 'Administrador' : 'Atendente'}</small></span><Settings size={17} /></NavLink>
        <button className="logout" disabled={busy} onClick={sair}><LogOut size={17} />{busy ? 'Saindo…' : 'Sair da conta'}</button>
      </div>
    </aside>
    <div className="work-area">
      <div className="topbar"><button className="menu-button icon-button" aria-label={open ? 'Fechar menu' : 'Abrir menu'} aria-expanded={open} onClick={() => setOpen(!open)}>{open ? <X /> : <Menu />}</button>
        <span className="breadcrumb">Meu petshop <ChevronRight size={13} /> <strong>{links.find(l => l.path === location.pathname)?.label || 'Minha conta'}</strong></span>
        <span className="topbar-tag"><span className="dot" />Gestão do petshop</span>
      </div>
      <main id="main"><Erro error={error} /><Outlet /></main>
      <footer className="app-footer"><span>Petshop · Gestão & cuidado</span><span>Feito para cuidar melhor.</span></footer>
    </div>
  </div>;
}
