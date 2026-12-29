import { Routes, Route, Navigate } from 'react-router-dom';
import { Protected } from './Auth';
import Layout from './components/Layout';
import Login from './Login';
import Dashboard from './Dashboard';
import Agendamentos from './Agendamentos';
import Cadastros from './Cadastros';
import Perfil from './Perfil';

export default function App() {
  return <Routes>
    <Route path="/login" element={<Login />} />
    <Route element={<Protected />}>
      <Route element={<Layout />}>
        <Route index element={<Dashboard />} />
        <Route path="agendamentos" element={<Agendamentos />} />
        <Route path="tutores" element={<Cadastros key="tutores" tipo="tutores" />} />
        <Route path="pets" element={<Cadastros key="pets" tipo="pets" />} />
        <Route path="perfil" element={<Perfil />} />
        <Route element={<Protected admin />}>
          <Route path="servicos" element={<Cadastros key="servicos" tipo="servicos" />} />
          <Route path="usuarios" element={<Cadastros key="usuarios" tipo="usuarios" />} />
        </Route>
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Route>
  </Routes>;
}
