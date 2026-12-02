package com.museo.egipcio.model;

/** Módulo del sistema al que pertenece un evento de la bitácora. */
public enum ModuloAuditoria {
    AUTENTICACION("Autenticación"),
    SEGURIDAD("Seguridad"),
    USUARIOS("Usuarios"),
    COMPRAS("Compras"),
    RESERVAS("Reservas"),
    EXPOSICIONES("Exposiciones"),
    GALERIA("Galería"),
    HISTORIA("Historia"),
    SERVICIOS("Servicios"),
    INFORMACION_MUSEO("Información del museo"),
    SALAS("Salas"),
    TIPOS_ENTRADA("Tipos de entrada"),
    HORARIOS("Horarios"),
    AUDITORIA("Auditoría"),
    SISTEMA("Sistema");

    private final String etiqueta;

    ModuloAuditoria(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
