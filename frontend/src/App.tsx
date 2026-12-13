import React, { useEffect, useState } from 'react';
import { api } from './api/client';
import { filtrarEquipos, filtrarSolicitudesLocal } from './domain/filtros';
import { Equipo, EstadoSolicitud, Solicitud, UsuarioSesion } from './domain/types';

type VistaActiva = 'catalogo' | 'reservar' | 'solicitudes';

export function App() {
  const [usuario, setUsuario] = useState<UsuarioSesion | null>(null);
  const [cargandoSesion, setCargandoSesion] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [infoMsg, setInfoMsg] = useState<string | null>(null);

  // Navegación y tema visual (en memoria React, sin localStorage)
  const [vista, setVista] = useState<VistaActiva>('catalogo');
  const [modoOscuro, setModoOscuro] = useState<boolean>(true);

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
  const [disponibilidadMsg, setDisponibilidadMsg] = useState<{ ok: boolean; texto: string } | null>(null);

  // Alta equipo (Laboratorista)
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

  const cambiarVista = (nuevaVista: VistaActiva) => {
    setErrorMsg(null);
    setInfoMsg(null);
    setVista(nuevaVista);
  };

  const reservarDesdeCatalogo = (equipoId: string) => {
    setEquipoSel(equipoId);
    setDisponibilidadMsg(null);
    cambiarVista('reservar');
  };

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    try {
      const u = await api.login(username, password);
      setUsuario(u);
      setVista('catalogo');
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
      setDisponibilidadMsg({
        ok: disp,
        texto: disp
          ? `Unidad ${equipoSel} DISPONIBLE para el periodo seleccionado.`
          : `Unidad ${equipoSel} NO DISPONIBLE (fuera de servicio o traslapada con otra reserva).`
      });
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
      setDisponibilidadMsg(null);
      await cargarDatos();
      setVista('solicitudes');
      setInfoMsg('Solicitud registrada correctamente en estado PENDIENTE.');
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

  const themeClass = modoOscuro ? 'app-shell dark' : 'app-shell light';

  if (cargandoSesion) {
    return (
      <div className={themeClass}>
        <div className="container"><p className="muted">Verificando sesión...</p></div>
      </div>
    );
  }

  if (!usuario) {
    return (
      <div className={themeClass}>
        <div className="login-wrapper">
          <div className="login-topbar">
            <span className="brand-chip">FACSISTEL · UPSE</span>
            <button type="button" onClick={() => setModoOscuro(!modoOscuro)} className="btn-theme">
              {modoOscuro ? '☀️ Modo Claro' : '🌙 Modo Oscuro'}
            </button>
          </div>

          <div className="card login-card">
            <h1>Préstamos Lab UPSE</h1>
            <p className="subtitle">Gestión de equipos tecnológicos · Sesión Server-Side + CSRF</p>

            {errorMsg && <div className="alert error">{errorMsg}</div>}
            {infoMsg && <div className="alert ok">{infoMsg}</div>}

            <div className="demo-pills">
              <button type="button" onClick={() => { setUsername('solic1'); setPassword('DemoSolic123!'); }}>
                Solicitante 1
              </button>
              <button type="button" onClick={() => { setUsername('solic2'); setPassword('DemoSolic456!'); }}>
                Solicitante 2
              </button>
              <button type="button" onClick={() => { setUsername('lab1'); setPassword('DemoLab123!'); }}>
                Laboratorista
              </button>
            </div>

            <form onSubmit={handleLogin} className="stack-form">
              <label>
                Usuario sintético
                <input value={username} onChange={(e) => setUsername(e.target.value)} required />
              </label>
              <label>
                Contraseña
                <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required />
              </label>
              <button type="submit" className="btn-primary btn-block">Iniciar sesión</button>
            </form>
          </div>
        </div>
      </div>
    );
  }

  const equiposFiltrados = filtrarEquipos(equipos, busquedaEquipo, soloOperativos);
  const solicitudesFiltradas = filtrarSolicitudesLocal(solicitudes, filtroEstado, filtroBusqueda);
  const operativosCount = equipos.filter((e) => e.operativo).length;
  const pendientesCount = solicitudes.filter((s) => s.estado === 'PENDIENTE').length;
  const activasCount = solicitudes.filter((s) => s.estado === 'APROBADA' || s.estado === 'ENTREGADA').length;

  return (
    <div className={themeClass}>
      {/* BARRA DE NAVEGACIÓN SUPERIOR */}
      <nav className="navbar">
        <div className="navbar-inner">
          <div className="brand-area">
            <span className="brand-dot"></span>
            <div>
              <strong>Préstamos Lab UPSE</strong>
              <small className="brand-sub">Control de Inventario y Reservas</small>
            </div>
          </div>

          <div className="nav-tabs">
            <button
              type="button"
              className={vista === 'catalogo' ? 'nav-tab active' : 'nav-tab'}
              onClick={() => cambiarVista('catalogo')}
            >
              Catálogo
              <span className="nav-count">{equipos.length}</span>
            </button>
            <button
              type="button"
              className={vista === 'reservar' ? 'nav-tab active' : 'nav-tab'}
              onClick={() => cambiarVista('reservar')}
            >
              {esLab ? 'Disponibilidad' : 'Reservar Equipo'}
            </button>
            <button
              type="button"
              className={vista === 'solicitudes' ? 'nav-tab active' : 'nav-tab'}
              onClick={() => cambiarVista('solicitudes')}
            >
              {esLab ? 'Solicitudes' : 'Mis Solicitudes'}
              <span className="nav-count">{solicitudes.length}</span>
            </button>
          </div>

          <div className="nav-actions">
            <button type="button" onClick={() => setModoOscuro(!modoOscuro)} className="btn-theme" title="Cambiar tema">
              {modoOscuro ? '☀️' : '🌙'}
            </button>
            <span className="user-pill">
              {usuario.username} · <strong>{esLab ? 'LAB' : 'SOLIC'}</strong>
            </span>
            <button type="button" onClick={handleLogout} className="btn-secondary">Salir</button>
          </div>
        </div>
      </nav>

      <main className="container">
        {/* RESUMEN RÁPIDO (KPIs) */}
        <div className="kpi-grid">
          <div className="kpi-card">
            <span className="kpi-label">Unidades Operativas</span>
            <strong className="kpi-value">{operativosCount} / {equipos.length}</strong>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Solicitudes Pendientes</span>
            <strong className="kpi-value">{pendientesCount}</strong>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Reservas Activas / En Uso</span>
            <strong className="kpi-value">{activasCount}</strong>
          </div>
        </div>

        {errorMsg && <div className="alert error">{errorMsg}</div>}
        {infoMsg && <div className="alert ok">{infoMsg}</div>}

        {/* VISTA 1: CATÁLOGO DE UNIDADES */}
        {vista === 'catalogo' && (
          <section className="card fade-in">
            <div className="section-header">
              <div>
                <h2>Catálogo de Unidades Identificables</h2>
                <p className="muted">Consulta el estado operativo de cada equipo del laboratorio.</p>
              </div>
              <div className="filters-row">
                <input
                  placeholder="Buscar por ID o nombre..."
                  value={busquedaEquipo}
                  onChange={(e) => setBusquedaEquipo(e.target.value)}
                />
                <label className="checkbox-inline">
                  <input type="checkbox" checked={soloOperativos} onChange={(e) => setSoloOperativos(e.target.checked)} />
                  Solo operativas
                </label>
              </div>
            </div>

            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Código</th>
                    <th>Equipo</th>
                    <th>Especificaciones</th>
                    <th>Estado</th>
                    <th>Acción</th>
                  </tr>
                </thead>
                <tbody>
                  {equiposFiltrados.map((eq) => (
                    <tr key={eq.id}>
                      <td><code className="code-id">{eq.id}</code></td>
                      <td><strong>{eq.nombre}</strong></td>
                      <td className="muted">{eq.descripcion}</td>
                      <td>
                        <span className={eq.operativo ? 'tag ok' : 'tag off'}>
                          {eq.operativo ? 'OPERATIVA' : 'FUERA DE SERVICIO'}
                        </span>
                      </td>
                      <td>
                        {esLab ? (
                          <button onClick={() => handleToggleOperativo(eq)} className="btn-small">
                            {eq.operativo ? 'Desactivar' : 'Reactivar'}
                          </button>
                        ) : (
                          <button
                            disabled={!eq.operativo}
                            onClick={() => reservarDesdeCatalogo(eq.id)}
                            className="btn-primary btn-small"
                          >
                            Reservar
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {esLab && (
              <div className="subpanel">
                <h3>Registrar nueva unidad en inventario</h3>
                <form onSubmit={handleCrearEquipo} className="form-grid">
                  <input placeholder="ID (ej. EQ-LAP-03)" value={nuevoEqId} onChange={(e) => setNuevoEqId(e.target.value)} required />
                  <input placeholder="Nombre del equipo" value={nuevoEqNombre} onChange={(e) => setNuevoEqNombre(e.target.value)} required />
                  <input placeholder="Descripción técnica" value={nuevoEqDesc} onChange={(e) => setNuevoEqDesc(e.target.value)} />
                  <button type="submit" className="btn-primary">Agregar unidad</button>
                </form>
              </div>
            )}
          </section>
        )}

        {/* VISTA 2: DISPONIBILIDAD Y CREACIÓN DE RESERVA */}
        {vista === 'reservar' && (
          <section className="card fade-in">
            <div className="section-header">
              <div>
                <h2>{esLab ? 'Consulta de Disponibilidad por Periodo' : 'Nueva Solicitud de Préstamo'}</h2>
                <p className="muted">Verifica que la unidad esté operativa y sin cruces de horario antes de confirmar.</p>
              </div>
            </div>

            <form onSubmit={handleCrearSolicitud} className="form-grid">
              <label>
                Unidad del laboratorio
                <select value={equipoSel} onChange={(e) => setEquipoSel(e.target.value)}>
                  {equipos.map((eq) => (
                    <option key={eq.id} value={eq.id}>
                      {eq.id} — {eq.nombre} {eq.operativo ? '' : '(Fuera de servicio)'}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Fecha y hora de inicio
                <input type="datetime-local" value={inicio} onChange={(e) => setInicio(e.target.value)} required />
              </label>
              <label>
                Fecha y hora de devolución
                <input type="datetime-local" value={fin} onChange={(e) => setFin(e.target.value)} required />
              </label>
              {!esLab && (
                <label>
                  Motivo académico (opcional)
                  <input placeholder="Ej. Práctica de Redes / Proyecto" value={motivo} onChange={(e) => setMotivo(e.target.value)} />
                </label>
              )}
              <div className="actions-row">
                <button type="button" onClick={verificarDisponibilidad} className="btn-secondary">
                  Verificar disponibilidad
                </button>
                {!esLab && <button type="submit" className="btn-primary">Confirmar solicitud</button>}
              </div>
            </form>

            {disponibilidadMsg && (
              <div className={disponibilidadMsg.ok ? 'alert ok mt-1' : 'alert error mt-1'}>
                {disponibilidadMsg.texto}
              </div>
            )}
          </section>
        )}

        {/* VISTA 3: GESTIÓN E HISTORIAL DE SOLICITUDES */}
        {vista === 'solicitudes' && (
          <section className="card fade-in">
            <div className="section-header">
              <div>
                <h2>{esLab ? 'Panel de Control de Solicitudes' : 'Historial de Mis Solicitudes'}</h2>
                <p className="muted">
                  {esLab
                    ? 'Aprueba, rechaza y registra entregas o devoluciones físicas.'
                    : 'Consulta el estado de tus reservas o cancela solicitudes pendientes/aprobadas.'}
                </p>
              </div>
              <div className="filters-row">
                <input
                  placeholder="Buscar ID, equipo o usuario..."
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
            </div>

            {solicitudesFiltradas.length === 0 ? (
              <div className="empty-state">
                <p>No hay solicitudes registradas con los filtros actuales.</p>
                {!esLab && (
                  <button type="button" className="btn-primary" onClick={() => cambiarVista('reservar')}>
                    Crear mi primera reserva
                  </button>
                )}
              </div>
            ) : (
              <div className="table-wrap">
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
                        <td><code className="code-id">{s.id}</code></td>
                        <td><strong>{s.equipoId}</strong></td>
                        <td>{s.solicitanteUsername}</td>
                        <td className="muted">
                          {s.periodo.inicio.replace('T', ' ')} → {s.periodo.fin.replace('T', ' ')}
                        </td>
                        <td><span className={`tag status-${s.estado.toLowerCase()}`}>{s.estado}</span></td>
                        <td className="actions-cell">
                          {!esLab && (s.estado === 'PENDIENTE' || s.estado === 'APROBADA') && (
                            <button onClick={() => handleAccion(s.id, 'cancelar')} className="btn-danger btn-small">Cancelar</button>
                          )}
                          {esLab && s.estado === 'PENDIENTE' && (
                            <>
                              <button onClick={() => handleAccion(s.id, 'aprobar')} className="btn-primary btn-small">Aprobar</button>
                              <button onClick={() => handleAccion(s.id, 'rechazar')} className="btn-danger btn-small">Rechazar</button>
                            </>
                          )}
                          {esLab && s.estado === 'APROBADA' && (
                            <button onClick={() => handleAccion(s.id, 'entregar')} className="btn-primary btn-small">Entregar</button>
                          )}
                          {esLab && s.estado === 'ENTREGADA' && (
                            <button onClick={() => handleAccion(s.id, 'devolver')} className="btn-primary btn-small">Devolver</button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        )}
      </main>
    </div>
  );
}