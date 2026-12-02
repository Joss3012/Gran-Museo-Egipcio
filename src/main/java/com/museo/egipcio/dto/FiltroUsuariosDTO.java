package com.museo.egipcio.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

/** Filtros GET del listado de usuarios del administrador. */
public class FiltroUsuariosDTO {

    /** Busca en nombre, apellido o correo. */
    private String texto;

    /** CLIENTE, EMPLEADO, ADMINISTRADOR o vacío (todos). */
    private String rol;

    /** "activos", "bloqueados" o vacío (todos). */
    private String estado;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate desde;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate hasta;

    private int pagina;

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }
    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public LocalDate getDesde() { return desde; }
    public void setDesde(LocalDate desde) { this.desde = desde; }
    public LocalDate getHasta() { return hasta; }
    public void setHasta(LocalDate hasta) { this.hasta = hasta; }
    public int getPagina() { return pagina; }
    public void setPagina(int pagina) { this.pagina = pagina; }
}
