import { useState, type FormEvent } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { PawPrint, ArrowRight, CalendarCheck, HeartHandshake, Eye, EyeOff, ShieldCheck } from 'lucide-react';
import { useAuth } from './Auth';
import { Erro } from './components/ui';

export default function Login() {
  const { user, login, notice } = useAuth();
  const location = useLocation();
  const [busy, setBusy] = useState(false);
  const [visible, setVisible] = useState(false);
  const [error, setError] = useState<unknown>();
  const from = (location.state as { from?: string } | null)?.from;
  if (user) return <Navigate to={from?.startsWith('/') && !from.startsWith('//') ? from : '/'} replace />;
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); const data = new FormData(event.currentTarget);
    setBusy(true); setError(undefined);
    try { await login(String(data.get('email')), String(data.get('senha'))); } catch (e) { setError(e); } finally { setBusy(false); }
  }
  return <div className="login-page">
    <section className="login-story"><div className="brand"><span className="brand-icon"><PawPrint /></span><span>petshop<small>GESTÃO & CUIDADO</small></span></div>
      <div className="login-copy"><span className="eyebrow">CUIDAR É O QUE IMPORTA</span><h1>Mais organização.<br />Mais tempo<br /><em>para cuidar.</em></h1>
        <p>Da primeira visita ao próximo banho. Tudo o que seu petshop precisa, no mesmo lugar.</p>
        <div className="story-features"><span><CalendarCheck size={21} />Uma agenda sem conflitos</span><span><HeartHandshake size={21} />Pets e tutores sempre por perto</span></div>
      </div><PawPrint className="story-paw" aria-hidden="true" strokeWidth={0.6} /><small>Um bom dia começa com tudo em dia.</small>
    </section>
    <section className="login-main"><div className="login-form"><span className="login-mini-logo"><PawPrint size={30} /></span><span className="eyebrow">BEM-VINDO DE VOLTA</span><h2>Entre no seu petshop</h2><p className="muted">Acesse sua conta para começar o dia.</p>
      {notice && <div className="notice" role="status">{notice}</div>}<Erro error={error} />
      <form onSubmit={submit}><fieldset disabled={busy}>
        <label>E-mail<input name="email" type="email" autoComplete="username" placeholder="voce@petshop.com" required maxLength={254} autoFocus /></label>
        <label>Senha<div className="password-input"><input name="senha" type={visible ? 'text' : 'password'} autoComplete="current-password" placeholder="Sua senha" required maxLength={128} />
          <button type="button" aria-label={visible ? 'Ocultar senha' : 'Mostrar senha'} onClick={() => setVisible(!visible)}>{visible ? <EyeOff size={18} /> : <Eye size={18} />}</button></div></label>
        <button className="primary login-submit" type="submit">{busy ? 'Entrando…' : 'Entrar na minha conta'}<ArrowRight size={18} /></button>
      </fieldset></form><p className="login-help">Ainda não tem acesso? Fale com o administrador do seu petshop.</p><div className="login-secure"><ShieldCheck size={16} />Acesso protegido · ADMIN e ATENDENTE</div>
    </div></section>
  </div>;
}
