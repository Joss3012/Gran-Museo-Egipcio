package com.museo.egipcio.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

/**
 * Filtros GET de los históricos. Las fechas se refieren a la fecha de compra o de
 * solicitud. No hay ningún campo de usuario: el propietario sale siempre de la sesión.
 */
public class FiltroHistorialDTO {

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate desde;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate hasta;

    /** PENDIENTE, APROBADA, RECHAZADA o vacío (todos). */
    private String estado;

    private int pagina;

    // Solo para los históricos generales del empleado (el binder del cliente no los acepta).
    /** Busca en código, nombre o correo del cliente. */
    private String texto;

    /** Sala del histórico de reservas (null = todas). */
    private Long sala;

    public String getTexto() {
        return texto;
    }

    public void setTexto(String texto) {
        this.texto = texto;
    }

    public Long getSala() {
        return sala;
    }

    public void setSala(Long sala) {
        this.sala = sala;
    }

    public LocalDate getDesde() {
        return desde;
    }

    public void setDesde(LocalDate desde) {
        this.desde = desde;
    }

    public LocalDate getHasta() {
        return hasta;
    }

    public void setHasta(LocalDate hasta) {
        this.hasta = hasta;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public int getPagina() {
        return pagina;
    }

    public void setPagina(int pagina) {
        this.pagina = pagina;
    }
}
