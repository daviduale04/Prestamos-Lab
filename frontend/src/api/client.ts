import { Equipo, EstadoSolicitud, OcupacionEquipo, Solicitud, UsuarioSesion } from '../domain/types';

function leerCookieXsrf(): string {
  const match = document.cookie.split('; ').find((row) => row.startsWith('XSRF-TOKEN='));
  return match ? decodeURIComponent(match.split('=')[1]) : '';
}

async function obtenerTokenCsrf(): Promise<{ headerName: string; token: string }> {
  const res = await fetch('/api/auth/csrf', { credentials: 'include' });
  if (!res.ok) {
    throw new Error('No se pudo obtener el token CSRF del servidor');
  }
  const data = await res.json();
  const cookieToken = leerCookieXsrf();
  return { headerName: data.headerName || 'X-XSRF-TOKEN', token: cookieToken || data.token };
}

async function mutar<T>(url: string, method: 'POST' | 'PUT' | 'PATCH', body?: unknown): Promise<T> {
  const csrf = await obtenerTokenCsrf();
  const headers: Record<string, string> = {
    [csrf.headerName]: csrf.token
  };
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  const res = await fetch(url, {
    method,
    credentials: 'include',
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined
  });
  if (!res.ok) {
    const errData = await res.json().catch(() => ({ error: 'Error HTTP ' + res.status }));
    throw new Error(errData.error || 'Error HTTP ' + res.status);
  }
  return res.json();
}

export const api = {
  async me(): Promise<UsuarioSesion | null> {
    const res = await fetch('/api/auth/me', { credentials: 'include' });
    if (res.status === 401) return null;
    if (!res.ok) throw new Error('Error verificando sesión');
    return res.json();
  },
  async login(username: string, password: string): Promise<UsuarioSesion> {
    const csrf = await obtenerTokenCsrf();
    const form = new URLSearchParams({ username, password });
    const res = await fetch('/api/auth/login', {
      method: 'POST',
      credentials: 'include',
      headers: {
        'Content-Type': 'application/x-www-form-urlencoded',
        [csrf.headerName]: csrf.token
      },
      body: form.toString()
    });
    if (!res.ok) {
      const err = await res.json().catch(() => ({ error: 'Credenciales inválidas' }));
      throw new Error(err.error || 'Credenciales inválidas');
    }
    const user: UsuarioSesion = await res.json();
    await obtenerTokenCsrf();
    return user;
  },
  async logout(): Promise<void> {
    const csrf = await obtenerTokenCsrf();
    await fetch('/api/auth/logout', {
      method: 'POST',
      credentials: 'include',
      headers: { [csrf.headerName]: csrf.token }
    });
    await obtenerTokenCsrf();
  },
  async listarOcupaciones(): Promise<OcupacionEquipo[]> {
    const res = await fetch('/api/equipos/ocupaciones', { credentials: 'include' });
    if (!res.ok) return [];
    return res.json();
  },
  async listarEquipos(): Promise<Equipo[]> {
    const res = await fetch('/api/equipos', { credentials: 'include' });
    if (!res.ok) throw new Error('Error cargando catálogo');
    return res.json();
  },
  async consultarDisponibilidad(equipoId: string, inicio: string, fin: string): Promise<boolean> {
    const params = new URLSearchParams({ inicio, fin });
    const res = await fetch('/api/equipos/' + encodeURIComponent(equipoId) + '/disponibilidad?' + params, { credentials: 'include' });
    if (!res.ok) {
      const err = await res.json().catch(() => ({ error: 'Error consultando disponibilidad' }));
      throw new Error(err.error);
    }
    const data = await res.json();
    return Boolean(data.disponible);
  },
  crearEquipo(data: Equipo): Promise<Equipo> { return mutar('/api/equipos', 'POST', data); },
  actualizarEquipo(id: string, data: Omit<Equipo, 'id'>): Promise<Equipo> { return mutar('/api/equipos/' + encodeURIComponent(id), 'PUT', data); },
  desactivarEquipo(id: string): Promise<Equipo> { return mutar('/api/equipos/' + encodeURIComponent(id) + '/desactivar', 'PATCH'); },
  async listarSolicitudes(filtros?: { estado?: EstadoSolicitud | ''; equipoId?: string; solicitante?: string; desde?: string; hasta?: string; }): Promise<Solicitud[]> {
    const params = new URLSearchParams();
    if (filtros?.estado) params.set('estado', filtros.estado);
    if (filtros?.equipoId) params.set('equipoId', filtros.equipoId);
    if (filtros?.solicitante) params.set('solicitante', filtros.solicitante);
    if (filtros?.desde) params.set('desde', filtros.desde);
    if (filtros?.hasta) params.set('hasta', filtros.hasta);
    const qs = params.toString();
    const res = await fetch('/api/solicitudes' + (qs ? '?' + qs : ''), { credentials: 'include' });
    if (!res.ok) throw new Error('Error listando solicitudes');
    return res.json();
  },
  crearSolicitud(data: { equipoId: string; inicio: string; fin: string; motivo: string }): Promise<Solicitud> { return mutar('/api/solicitudes', 'POST', data); },
  accionSolicitud(id: string, accion: 'aprobar' | 'rechazar' | 'cancelar' | 'entregar' | 'devolver'): Promise<Solicitud> { return mutar('/api/solicitudes/' + encodeURIComponent(id) + '/' + accion, 'POST'); }
};
