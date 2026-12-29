export type Perfil = 'ADMIN' | 'ATENDENTE';
export type Situacao = 'AGENDADO' | 'CONCLUIDO' | 'CANCELADO';
export interface Usuario { id: string; nome: string; email: string; perfil: Perfil; ativo: boolean }
export interface Tutor { id: string; nome: string; telefone: string; email: string; endereco: string; ativo: boolean }
export interface Pet { id: string; nome: string; especie: string; raca: string | null; dataNascimento: string | null; peso: number | null; observacoes: string | null; tutorId: string; tutorNome: string; ativo: boolean }
export interface Servico { id: string; nome: string; preco: number; duracaoMinutos: number; ativo: boolean }
export interface Agendamento {
  id: string; petId: string; servicoId: string; dataHora: string; fim: string;
  duracaoMinutos: number; valorCobrado: number; situacao: Situacao;
  petNome: string; tutorNome: string; servicoNome: string;
}
export interface Pagina<T> { conteudo: T[]; pagina: number; tamanho: number; totalElementos: number; totalPaginas: number }
export interface Resumo {
  data: string; fusoHorario: string; atualizadoEm: string; tutoresAtivos: number; petsAtivos: number;
  agendamentos: Record<Situacao, number>; ocupacaoAtual: number; capacidadeSimultanea: number; faturamentoDia: number;
}
export interface Token { token: string; tipo: string; expiraEm: string }
export interface Problem { detail?: string; title?: string; campos?: Record<string, string> }
