package com.museo.egipcio.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

/** Filtros GET de la bitácora. Solo sirven para consultar: nunca modifican eventos. */
public class BitacoraFiltroDTO {

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate desde;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate hasta;

    /** Nombre o correo del responsable. */
    private String usuario;

    /** CLIENTE, EMPLEADO, ADMINISTRADOR, ANONIMO, NO_REGISTRADO o vacío. */
    private String rol;

    private String modulo;
    private String accion;
    private String ip;
    private String resultado;
    private int pagina;

    /** 20, 50 o 100 registros por página. */
    private int tamanio = 20;

    public LocalDate getDesde() { return desde; }
    public void setDesde(LocalDate desde) { this.desde = desde; }
    public LocalDate getHasta() { return hasta; }
    public void setHasta(LocalDate hasta) { this.hasta = hasta; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }
    public String getModulo() { return modulo; }
    public void setModulo(String modulo) { this.modulo = modulo; }
    public String getAccion() { return accion; }
    public void setAccion(String accion) { this.accion = accion; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public String getResultado() { return resultado; }
    public void setResultado(String resultado) { this.resultado = resultado; }
    public int getPagina() { return pagina; }
    public void setPagina(int pagina) { this.pagina = pagina; }
    public int getTamanio() { return tamanio; }
    public void setTamanio(int tamanio) { this.tamanio = tamanio; }
}
