export type Perfil = 'ROLE_SOLICITANTE' | 'ROLE_LABORATORISTA';

export interface UsuarioSesion {
  username: string;
  role: Perfil;
}

export interface Equipo {
  id: string;
  nombre: string;
  descripcion: string;
  operativo: boolean;
}

export type EstadoSolicitud =
  | 'PENDIENTE'
  | 'APROBADA'
  | 'RECHAZADA'
  | 'CANCELADA'
  | 'ENTREGADA'
  | 'DEVUELTA';

export interface Solicitud {
  id: string;
  equipoId: string;
  solicitanteUsername: string;
  periodo: {
    inicio: string;
    fin: string;
  };
  motivo: string;
  estado: EstadoSolicitud;
  creadaEn: string;
  resueltaEn?: string | null;
  canceladaEn?: string | null;
  entregadaEn?: string | null;
  devueltaEn?: string | null;
}

export interface OcupacionEquipo {
  equipoId: string;
  estado: 'APROBADA' | 'ENTREGADA';
  inicio: string;
  fin: string;
}