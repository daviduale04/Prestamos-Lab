import { Equipo, EstadoSolicitud, Solicitud } from './types';

export const filtrarEquipos = (equipos: readonly Equipo[], texto: string, soloOperativos: boolean): Equipo[] => {
  const q = texto.trim().toLowerCase();
  return equipos.filter((e) => {
    if (soloOperativos && !e.operativo) return false;
    if (!q) return true;
    return e.id.toLowerCase().includes(q) || e.nombre.toLowerCase().includes(q);
  });
};

export const filtrarSolicitudesLocal = (
  solicitudes: readonly Solicitud[],
  estado: EstadoSolicitud | '',
  busqueda: string
): Solicitud[] => {
  const q = busqueda.trim().toLowerCase();
  return solicitudes.filter((s) => {
    if (estado && s.estado !== estado) return false;
    if (!q) return true;
    return (
      s.id.toLowerCase().includes(q) ||
      s.equipoId.toLowerCase().includes(q) ||
      s.solicitanteUsername.toLowerCase().includes(q)
    );
  });
};