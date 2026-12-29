import { useState, type FormEvent } from 'react';
import { KeyRound, ShieldCheck } from 'lucide-react';
import { useAuth } from './Auth';
import { api, json } from './api';
import { Erro, PageHeading } from './components/ui';

export default function Perfil() {
  const { user, clear } = useAuth();
  const [busy, setBusy] = useState(false); const [error, setError] = useState<unknown>();
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); const form = new FormData(event.currentTarget);
    if (form.get('novaSenha') !== form.get('confirmacao')) { setError(new Error('A confirmação não corresponde à nova senha.')); return; }
    setBusy(true); setError(undefined);
    try { await api('/autenticacao/senha', json('PATCH', { senhaAtual: form.get('senhaAtual'), novaSenha: form.get('novaSenha') })); clear('Senha alterada. Entre com sua nova senha.'); }
    catch (e) { setError(e); } finally { setBusy(false); }
  }
  return <><PageHeading eyebrow="SEU ACESSO" title="Minha conta" description="Seus dados e a segurança da sua conta." />
    <div className="profile-grid"><section className="panel profile-summary"><span className="avatar large">{user?.nome[0]}</span><h2>{user?.nome}</h2><p>{user?.email}</p><span className="badge badge-true"><ShieldCheck size={14} />{user?.perfil === 'ADMIN' ? 'Administrador' : 'Atendente'}</span></section>
      <section className="panel"><div className="section-heading"><h2><KeyRound size={20} />Alterar senha</h2></div><p className="muted">Ao alterar a senha, todos os seus acessos serão encerrados.</p><Erro error={error} />
        <form onSubmit={submit}><fieldset disabled={busy} className="form-grid">
          <label className="span-2">Senha atual<input type="password" name="senhaAtual" required maxLength={128} autoComplete="current-password" /></label>
          <label>Nova senha<input type="password" name="novaSenha" required minLength={12} maxLength={128} autoComplete="new-password" /><small>De 12 a 128 caracteres.</small></label>
          <label>Confirme a nova senha<input type="password" name="confirmacao" required minLength={12} maxLength={128} autoComplete="new-password" /></label>
          <div className="form-actions span-2"><button className="primary" type="submit">{busy ? 'Salvando…' : 'Alterar senha'}</button></div>
        </fieldset></form>
      </section></div>
  </>;
}
