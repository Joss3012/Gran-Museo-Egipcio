package com.museo.egipcio.model;

/**
 * Acciones registradas en la bitácora. Cada acción sabe a qué módulo pertenece y
 * cuál es su resultado, así la clasificación es la misma para los eventos nuevos
 * y para los antiguos (se deduce del nombre de la acción, sin inventar datos).
 */
public enum AccionBitacora {
    REGISTRO_USUARIO(ModuloAuditoria.AUTENTICACION, ResultadoAuditoria.EXITOSO),
    LOGIN_EXITOSO(ModuloAuditoria.AUTENTICACION, ResultadoAuditoria.EXITOSO),
    LOGIN_FALLIDO(ModuloAuditoria.AUTENTICACION, ResultadoAuditoria.FALLIDO),
    ACCESO_CUENTA_BLOQUEADA(ModuloAuditoria.AUTENTICACION, ResultadoAuditoria.DENEGADO),
    LOGOUT(ModuloAuditoria.AUTENTICACION, ResultadoAuditoria.EXITOSO),
    ACCESO_DENEGADO(ModuloAuditoria.SEGURIDAD, ResultadoAuditoria.DENEGADO),
    COMPRA_TICKET_REGISTRADA(ModuloAuditoria.COMPRAS, ResultadoAuditoria.EXITOSO),
    RESERVA_SALA_REGISTRADA(ModuloAuditoria.RESERVAS, ResultadoAuditoria.EXITOSO),
    CAMBIO_PASSWORD(ModuloAuditoria.SEGURIDAD, ResultadoAuditoria.EXITOSO),
    CAMBIO_PASSWORD_FALLIDO(ModuloAuditoria.SEGURIDAD, ResultadoAuditoria.FALLIDO),
    EXPOSICION_CREADA(ModuloAuditoria.EXPOSICIONES, ResultadoAuditoria.EXITOSO),
    EXPOSICION_ACTUALIZADA(ModuloAuditoria.EXPOSICIONES, ResultadoAuditoria.EXITOSO),
    EXPOSICION_DESACTIVADA(ModuloAuditoria.EXPOSICIONES, ResultadoAuditoria.EXITOSO),
    EXPOSICION_ACTIVADA(ModuloAuditoria.EXPOSICIONES, ResultadoAuditoria.EXITOSO),
    IMAGEN_GALERIA_CREADA(ModuloAuditoria.GALERIA, ResultadoAuditoria.EXITOSO),
    IMAGEN_GALERIA_ACTUALIZADA(ModuloAuditoria.GALERIA, ResultadoAuditoria.EXITOSO),
    IMAGEN_GALERIA_DESACTIVADA(ModuloAuditoria.GALERIA, ResultadoAuditoria.EXITOSO),
    IMAGEN_GALERIA_ACTIVADA(ModuloAuditoria.GALERIA, ResultadoAuditoria.EXITOSO),
    CONTENIDO_HISTORICO_CREADO(ModuloAuditoria.HISTORIA, ResultadoAuditoria.EXITOSO),
    CONTENIDO_HISTORICO_ACTUALIZADO(ModuloAuditoria.HISTORIA, ResultadoAuditoria.EXITOSO),
    CONTENIDO_HISTORICO_DESACTIVADO(ModuloAuditoria.HISTORIA, ResultadoAuditoria.EXITOSO),
    CONTENIDO_HISTORICO_ACTIVADO(ModuloAuditoria.HISTORIA, ResultadoAuditoria.EXITOSO),
    MODELO_3D_ACTUALIZADO(ModuloAuditoria.HISTORIA, ResultadoAuditoria.EXITOSO),
    MODELO_3D_DESACTIVADO(ModuloAuditoria.HISTORIA, ResultadoAuditoria.EXITOSO),
    MODELO_3D_ACTIVADO(ModuloAuditoria.HISTORIA, ResultadoAuditoria.EXITOSO),
    SERVICIO_CREADO(ModuloAuditoria.SERVICIOS, ResultadoAuditoria.EXITOSO),
    SERVICIO_ACTUALIZADO(ModuloAuditoria.SERVICIOS, ResultadoAuditoria.EXITOSO),
    SERVICIO_DESACTIVADO(ModuloAuditoria.SERVICIOS, ResultadoAuditoria.EXITOSO),
    SERVICIO_ACTIVADO(ModuloAuditoria.SERVICIOS, ResultadoAuditoria.EXITOSO),
    INFORMACION_MUSEO_ACTUALIZADA(ModuloAuditoria.INFORMACION_MUSEO, ResultadoAuditoria.EXITOSO),
    INFORMACION_MUSEO_DESACTIVADA(ModuloAuditoria.INFORMACION_MUSEO, ResultadoAuditoria.EXITOSO),
    INFORMACION_MUSEO_ACTIVADA(ModuloAuditoria.INFORMACION_MUSEO, ResultadoAuditoria.EXITOSO),
    SALA_CREADA(ModuloAuditoria.SALAS, ResultadoAuditoria.EXITOSO),
    SALA_ACTUALIZADA(ModuloAuditoria.SALAS, ResultadoAuditoria.EXITOSO),
    SALA_DESACTIVADA(ModuloAuditoria.SALAS, ResultadoAuditoria.EXITOSO),
    SALA_ACTIVADA(ModuloAuditoria.SALAS, ResultadoAuditoria.EXITOSO),
    TIPO_ENTRADA_CREADO(ModuloAuditoria.TIPOS_ENTRADA, ResultadoAuditoria.EXITOSO),
    TIPO_ENTRADA_ACTUALIZADO(ModuloAuditoria.TIPOS_ENTRADA, ResultadoAuditoria.EXITOSO),
    TIPO_ENTRADA_DESACTIVADO(ModuloAuditoria.TIPOS_ENTRADA, ResultadoAuditoria.EXITOSO),
    TIPO_ENTRADA_ACTIVADO(ModuloAuditoria.TIPOS_ENTRADA, ResultadoAuditoria.EXITOSO),
    HORARIO_CREADO(ModuloAuditoria.HORARIOS, ResultadoAuditoria.EXITOSO),
    HORARIO_ACTUALIZADO(ModuloAuditoria.HORARIOS, ResultadoAuditoria.EXITOSO),
    HORARIO_DESACTIVADO(ModuloAuditoria.HORARIOS, ResultadoAuditoria.EXITOSO),
    HORARIO_ACTIVADO(ModuloAuditoria.HORARIOS, ResultadoAuditoria.EXITOSO),
    HORARIOS_GENERADOS(ModuloAuditoria.HORARIOS, ResultadoAuditoria.EXITOSO),
    USUARIO_CREADO_ADMIN(ModuloAuditoria.USUARIOS, ResultadoAuditoria.EXITOSO),
    USUARIO_ACTUALIZADO(ModuloAuditoria.USUARIOS, ResultadoAuditoria.EXITOSO),
    USUARIO_BLOQUEADO(ModuloAuditoria.USUARIOS, ResultadoAuditoria.EXITOSO),
    USUARIO_DESBLOQUEADO(ModuloAuditoria.USUARIOS, ResultadoAuditoria.EXITOSO),
    ROL_USUARIO_MODIFICADO(ModuloAuditoria.USUARIOS, ResultadoAuditoria.EXITOSO),
    COMPRA_TICKET_APROBADA(ModuloAuditoria.COMPRAS, ResultadoAuditoria.EXITOSO),
    COMPRA_TICKET_RECHAZADA(ModuloAuditoria.COMPRAS, ResultadoAuditoria.EXITOSO),
    RESERVA_SALA_APROBADA(ModuloAuditoria.RESERVAS, ResultadoAuditoria.EXITOSO),
    RESERVA_SALA_RECHAZADA(ModuloAuditoria.RESERVAS, ResultadoAuditoria.EXITOSO),
    BITACORA_EXPORTADA(ModuloAuditoria.AUDITORIA, ResultadoAuditoria.EXITOSO);

    private final ModuloAuditoria modulo;
    private final ResultadoAuditoria resultado;

    AccionBitacora(ModuloAuditoria modulo, ResultadoAuditoria resultado) {
        this.modulo = modulo;
        this.resultado = resultado;
    }

    public ModuloAuditoria getModulo() {
        return modulo;
    }

    public ResultadoAuditoria getResultado() {
        return resultado;
    }

    /**
     * Intentos de inicio de sesión no completados: la persona no estaba autenticada,
     * así que el evento se guarda con rol ANONIMO aunque se conozca la cuenta intentada.
     */
    public boolean esSinAutenticar() {
        return this == LOGIN_FALLIDO || this == ACCESO_CUENTA_BLOQUEADA;
    }

    /** Acción a partir del texto guardado en la base, o null si no es reconocida. */
    public static AccionBitacora desde(String nombre) {
        for (AccionBitacora accion : values()) {
            if (accion.name().equals(nombre)) {
                return accion;
            }
        }
        return null;
    }
}
