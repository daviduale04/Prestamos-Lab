import React, { useEffect, useState } from 'react';
import { api } from './api/client';
import { filtrarEquipos, filtrarSolicitudesLocal } from './domain/filtros';
import { Equipo, EstadoSolicitud, Solicitud, UsuarioSesion } from './domain/types';

export function App() {
  const [usuario, setUsuario] = useState<UsuarioSesion | null>(null);
  const [cargandoSesion, setCargandoSesion] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [infoMsg, setInfoMsg] = useState<string | null>(null);

  // Login form
  const [username, setUsername] = useState('solic1');
  const [password, setPassword] = useState('DemoSolic123!');

  // Datos principales
  const [equipos, setEquipos] = useState<Equipo[]>([]);
  const [solicitudes, setSolicitudes] = useState<Solicitud[]>([]);
  const [busquedaEquipo, setBusquedaEquipo] = useState('');
  const [soloOperativos, setSoloOperativos] = useState(false);

  // Consulta disponibilidad + nueva solicitud
  const [equipoSel, setEquipoSel] = useState('');
  const [inicio, setInicio] = useState('2026-12-15T09:00');
  const [fin, setFin] = useState('2026-12-15T11:00');
  const [motivo, setMotivo] = useState('');
  const [disponibilidadMsg, setDisponibilidadMsg] = useState<string | null>(null);

  // Alta/edición equipo (Laboratorista)
  const [nuevoEqId, setNuevoEqId] = useState('');
  const [nuevoEqNombre, setNuevoEqNombre] = useState('');
  const [nuevoEqDesc, setNuevoEqDesc] = useState('');

  // Filtros solicitudes
  const [filtroEstado, setFiltroEstado] = useState<EstadoSolicitud | ''>('');
  const [filtroBusqueda, setFiltroBusqueda] = useState('');

  const esLab = usuario?.role === 'ROLE_LABORATORISTA';

  const cargarDatos = async () => {
    try {
      const [eqs, sols] = await Promise.all([api.listarEquipos(), api.listarSolicitudes()]);
      setEquipos(eqs);
      setSolicitudes(sols);
      if (!equipoSel && eqs.length > 0) setEquipoSel(eqs[0].id);
    } catch (e: unknown) {
      setErrorMsg(e instanceof Error ? e.message : 'Error cargando datos');
    }
  };

  useEffect(() => {
    api.me()
      .then((u) => {
        setUsuario(u);
        if (u) cargarDatos();
      })
      .finally(() => setCargandoSesion(false));
  }, []);

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    try {
      const u = await api.login(username, password);
      setUsuario(u);
      await cargarDatos();
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : 'Error de autenticación');
    }
  };

  const handleLogout = async () => {
    await api.logout();
    setUsuario(null);
    setEquipos([]);
    setSolicitudes([]);
    setInfoMsg('Sesión cerrada de forma segura.');
  };

  const verificarDisponibilidad = async () => {
    setErrorMsg(null);
    setDisponibilidadMsg(null);
    try {
      const disp = await api.consultarDisponibilidad(equipoSel, `${inicio}:00`, `${fin}:00`);
      setDisponibilidadMsg(
        disp
          ? `Unidad ${equipoSel} DISPONIBLE para el periodo indicado.`
          : `Unidad ${equipoSel} NO DISPONIBLE (fuera de servicio o periodo traslapado).`
      );
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : 'Error verificando disponibilidad');
    }
  };

  const handleCrearSolicitud = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    setInfoMsg(null);
    try {
      await api.crearSolicitud({
        equipoId: equipoSel,
        inicio: `${inicio}:00`,
        fin: `${fin}:00`,
        motivo
      });
      setMotivo('');
      setInfoMsg('Solicitud registrada correctamente en estado PENDIENTE.');
      await cargarDatos();
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : 'No se pudo crear la solicitud');
    }
  };

  const handleCrearEquipo = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    try {
      await api.crearEquipo({
        id: nuevoEqId.trim(),
        nombre: nuevoEqNombre.trim(),
        descripcion: nuevoEqDesc.trim(),
        operativo: true
      });
      setNuevoEqId('');
      setNuevoEqNombre('');
      setNuevoEqDesc('');
      setInfoMsg('Unidad agregada al catálogo.');
      await cargarDatos();
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : 'Error creando equipo');
    }
  };

  const handleToggleOperativo = async (eq: Equipo) => {
    setErrorMsg(null);
    try {
      if (eq.operativo) {
        await api.desactivarEquipo(eq.id);
      } else {
        await api.actualizarEquipo(eq.id, { nombre: eq.nombre, descripcion: eq.descripcion, operativo: true });
      }
      await cargarDatos();
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : 'Error actualizando unidad');
    }
  };

  const handleAccion = async (id: string, accion: 'aprobar' | 'rechazar' | 'cancelar' | 'entregar' | 'devolver') => {
    setErrorMsg(null);
    setInfoMsg(null);
    try {
      await api.accionSolicitud(id, accion);
      setInfoMsg(`Acción '${accion.toUpperCase()}' aplicada a ${id}.`);
      await cargarDatos();
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : 'Transición rechazada');
    }
  };

  if (cargandoSesion) return <div className="container"><p>Verificando sesión...</p></div>;

  if (!usuario) {
    return (
      <div className="container login-box">
        <h1>Préstamos Lab UPSE</h1>
        <p className="subtitle">Acceso con cuentas sintéticas de entorno (Sesión Server-Side + CSRF)</p>
        {errorMsg && <div className="alert error">{errorMsg}</div>}
        {infoMsg && <div className="alert ok">{infoMsg}</div>}

        <div className="demo-pills">
          <button type="button" onClick={() => { setUsername('solic1'); setPassword('DemoSolic123!'); }}>
            Demo Solicitante 1
          </button>
          <button type="button" onClick={() => { setUsername('solic2'); setPassword('DemoSolic456!'); }}>
            Demo Solicitante 2
          </button>
          <button type="button" onClick={() => { setUsername('lab1'); setPassword('DemoLab123!'); }}>
            Demo Laboratorista
          </button>
        </div>

        <form onSubmit={handleLogin} className="card form-grid">
          <label>
            Usuario sintético
            <input value={username} onChange={(e) => setUsername(e.target.value)} required />
          </label>
          <label>
            Contraseña
            <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required />
          </label>
          <button type="submit" className="btn-primary">Iniciar sesión</button>
        </form>
      </div>
    );
  }

  const equiposFiltrados = filtrarEquipos(equipos, busquedaEquipo, soloOperativos);
  const solicitudesFiltradas = filtrarSolicitudesLocal(solicitudes, filtroEstado, filtroBusqueda);

  return (
    <div className="container">
      <header className="topbar">
        <div>
          <h1>Préstamos de Equipos de Laboratorio</h1>
          <span className="badge">{usuario.username} · {esLab ? 'LABORATORISTA' : 'SOLICITANTE'}</span>
        </div>
        <button onClick={handleLogout} className="btn-secondary">Cerrar sesión</button>
      </header>

      {errorMsg && <div className="alert error">{errorMsg}</div>}
      {infoMsg && <div className="alert ok">{infoMsg}</div>}

      <section className="card">
        <h2>1. Catálogo de Unidades y Disponibilidad</h2>
        <div className="filters-row">
          <input
            placeholder="Buscar unidad por ID o nombre..."
            value={busquedaEquipo}
            onChange={(e) => setBusquedaEquipo(e.target.value)}
          />
          <label className="checkbox-inline">
            <input type="checkbox" checked={soloOperativos} onChange={(e) => setSoloOperativos(e.target.checked)} />
            Solo operativas
          </label>
        </div>

        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>Equipo</th>
              <th>Descripción</th>
              <th>Estado</th>
              {esLab && <th>Administración</th>}
            </tr>
          </thead>
          <tbody>
            {equiposFiltrados.map((eq) => (
              <tr key={eq.id}>
                <td><strong>{eq.id}</strong></td>
                <td>{eq.nombre}</td>
                <td>{eq.descripcion}</td>
                <td>
                  <span className={eq.operativo ? 'tag ok' : 'tag off'}>
                    {eq.operativo ? 'OPERATIVA' : 'FUERA DE SERVICIO'}
                  </span>
                </td>
                {esLab && (
                  <td>
                    <button onClick={() => handleToggleOperativo(eq)} className="btn-small">
                      {eq.operativo ? 'Desactivar' : 'Reactivar'}
                    </button>
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </table>

        {esLab && (
          <form onSubmit={handleCrearEquipo} className="inline-form">
            <input placeholder="ID (ej. EQ-LAP-03)" value={nuevoEqId} onChange={(e) => setNuevoEqId(e.target.value)} required />
            <input placeholder="Nombre equipo" value={nuevoEqNombre} onChange={(e) => setNuevoEqNombre(e.target.value)} required />
            <input placeholder="Descripción" value={nuevoEqDesc} onChange={(e) => setNuevoEqDesc(e.target.value)} />
            <button type="submit" className="btn-primary">Agregar unidad</button>
          </form>
        )}
      </section>

      <section className="card">
        <h2>2. Consultar Disponibilidad { !esLab && 'y Crear Reserva' }</h2>
        <form onSubmit={handleCrearSolicitud} className="form-grid">
          <label>
            Unidad
            <select value={equipoSel} onChange={(e) => setEquipoSel(e.target.value)}>
              {equipos.map((eq) => (
                <option key={eq.id} value={eq.id}>{eq.id} - {eq.nombre}</option>
              ))}
            </select>
          </label>
          <label>
            Inicio
            <input type="datetime-local" value={inicio} onChange={(e) => setInicio(e.target.value)} required />
          </label>
          <label>
            Fin
            <input type="datetime-local" value={fin} onChange={(e) => setFin(e.target.value)} required />
          </label>
          {!esLab && (
            <label>
              Motivo (opcional)
              <input placeholder="Práctica de laboratorio / tesis" value={motivo} onChange={(e) => setMotivo(e.target.value)} />
            </label>
          )}
          <div className="actions-row">
            <button type="button" onClick={verificarDisponibilidad} className="btn-secondary">
              Verificar disponibilidad
            </button>
            {!esLab && <button type="submit" className="btn-primary">Solicitar préstamo</button>}
          </div>
        </form>
        {disponibilidadMsg && <p className="info-note">{disponibilidadMsg}</p>}
      </section>

      <section className="card">
        <h2>3. {esLab ? 'Todas las Solicitudes' : 'Mis Solicitudes'}</h2>
        <div className="filters-row">
          <input
            placeholder="Filtrar por ID solicitud, equipo o solicitante..."
            value={filtroBusqueda}
            onChange={(e) => setFiltroBusqueda(e.target.value)}
          />
          <select value={filtroEstado} onChange={(e) => setFiltroEstado(e.target.value as EstadoSolicitud | '')}>
            <option value="">Todos los estados</option>
            <option value="PENDIENTE">PENDIENTE</option>
            <option value="APROBADA">APROBADA</option>
            <option value="ENTREGADA">ENTREGADA</option>
            <option value="DEVUELTA">DEVUELTA</option>
            <option value="RECHAZADA">RECHAZADA</option>
            <option value="CANCELADA">CANCELADA</option>
          </select>
        </div>

        <table>
          <thead>
            <tr>
              <th>Solicitud</th>
              <th>Unidad</th>
              <th>Solicitante</th>
              <th>Periodo</th>
              <th>Estado</th>
              <th>Acciones</th>
            </tr>
          </thead>
          <tbody>
            {solicitudesFiltradas.map((s) => (
              <tr key={s.id}>
                <td><strong>{s.id}</strong></td>
                <td>{s.equipoId}</td>
                <td>{s.solicitanteUsername}</td>
                <td>{s.periodo.inicio.replace('T', ' ')} → {s.periodo.fin.replace('T', ' ')}</td>
                <td><span className="tag">{s.estado}</span></td>
                <td className="actions-cell">
                  {!esLab && (s.estado === 'PENDIENTE' || s.estado === 'APROBADA') && (
                    <button onClick={() => handleAccion(s.id, 'cancelar')} className="btn-danger">Cancelar</button>
                  )}
                  {esLab && s.estado === 'PENDIENTE' && (
                    <>
                      <button onClick={() => handleAccion(s.id, 'aprobar')} className="btn-primary">Aprobar</button>
                      <button onClick={() => handleAccion(s.id, 'rechazar')} className="btn-danger">Rechazar</button>
                    </>
                  )}
                  {esLab && s.estado === 'APROBADA' && (
                    <button onClick={() => handleAccion(s.id, 'entregar')} className="btn-primary">Registrar Entrega</button>
                  )}
                  {esLab && s.estado === 'ENTREGADA' && (
                    <button onClick={() => handleAccion(s.id, 'devolver')} className="btn-primary">Registrar Devolución</button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>
    </div>
  );
}