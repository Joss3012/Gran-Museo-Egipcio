package com.museo.egipcio.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.dto.FiltroHistorialDTO;
import com.museo.egipcio.model.Compra;
import com.museo.egipcio.model.EstadoCompra;
import com.museo.egipcio.model.EstadoReserva;
import com.museo.egipcio.model.ReservaSala;
import com.museo.egipcio.repository.CompraRepository;
import com.museo.egipcio.repository.DetalleCompraRepository;
import com.museo.egipcio.repository.ReservaSalaRepository;

/**
 * Históricos generales de compras y reservas de TODOS los clientes para el
 * EMPLEADO. Solo lectura: aquí no se aprueba, rechaza ni modifica nada.
 */
@Service
public class HistorialGeneralService {

    public static final int TAMANO_PAGINA = 10;
    private static final LocalDate FECHA_MINIMA = LocalDate.of(2000, 1, 1);
    private static final LocalDate FECHA_MAXIMA = LocalDate.of(2100, 1, 1);
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_TABLA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final CompraRepository compraRepository;
    private final DetalleCompraRepository detalleRepository;
    private final ReservaSalaRepository reservaRepository;
    private final Clock reloj;

    public HistorialGeneralService(CompraRepository compraRepository, DetalleCompraRepository detalleRepository,
            ReservaSalaRepository reservaRepository, Clock reloj) {
        this.compraRepository = compraRepository;
        this.detalleRepository = detalleRepository;
        this.reservaRepository = reservaRepository;
        this.reloj = reloj;
    }

    public record FilaCompra(String codigo, String cliente, String correo, String fechaCompra, String fechaVisita,
            String hora, BigDecimal total, String estado) {
    }

    public record FilaReserva(String codigo, String cliente, String correo, String sala, String fechaSolicitud,
            String fechaEvento, String horaInicio, String horaFin, int asistentes, BigDecimal total, String estado) {
    }

    /** Indicadores de TODAS las compras del filtro (no solo de la página visible). */
    public record IndicadoresCompras(long compras, long entradas, long pendientes, long aprobadas, long rechazadas,
            BigDecimal importeAprobado) {
    }

    @Transactional(readOnly = true)
    public Page<FilaCompra> compras(FiltroHistorialDTO filtro) {
        PageRequest pagina = PageRequest.of(Math.max(filtro.getPagina(), 0), TAMANO_PAGINA,
                Sort.by(Sort.Direction.DESC, "fechaCompra"));
        return compraRepository.buscarHistorialGeneral(estadosCompra(filtro), inicio(filtro), fin(filtro),
                texto(filtro), pagina).map(this::aFila);
    }

    /** Usa consultas agregadas; las entradas se suman por detalle para no multiplicar totales. */
    @Transactional(readOnly = true)
    public IndicadoresCompras indicadores(FiltroHistorialDTO filtro) {
        Object[] fila = compraRepository.indicadoresGenerales(estadosCompra(filtro), inicio(filtro), fin(filtro),
                texto(filtro), EstadoCompra.PENDIENTE, EstadoCompra.APROBADA, EstadoCompra.RECHAZADA).get(0);
        long entradas = detalleRepository.sumarEntradasHistorialGeneral(estadosCompra(filtro), inicio(filtro),
                fin(filtro), texto(filtro));
        return new IndicadoresCompras(numero(fila[0]), entradas, numero(fila[1]), numero(fila[2]), numero(fila[3]),
                fila[4] == null ? BigDecimal.ZERO : new BigDecimal(fila[4].toString()).setScale(2));
    }

    @Transactional(readOnly = true)
    public Page<FilaReserva> reservas(FiltroHistorialDTO filtro) {
        PageRequest pagina = PageRequest.of(Math.max(filtro.getPagina(), 0), TAMANO_PAGINA,
                Sort.by(Sort.Direction.DESC, "fechaSolicitud"));
        EnumSet<EstadoReserva> estados = esEstado(filtro.getEstado())
                ? EnumSet.of(EstadoReserva.valueOf(filtro.getEstado())) : EnumSet.allOf(EstadoReserva.class);
        Long sala = filtro.getSala() == null ? 0L : filtro.getSala();
        return reservaRepository.buscarHistorialGeneral(estados, inicio(filtro), fin(filtro), sala, texto(filtro),
                pagina).map(this::aFila);
    }

    /** Mensaje de error del filtro, o null si es correcto. */
    public String validar(FiltroHistorialDTO filtro) {
        if (filtro.getDesde() != null && filtro.getHasta() != null && filtro.getDesde().isAfter(filtro.getHasta())) {
            return "La fecha inicial no puede ser posterior a la fecha final.";
        }
        if (filtro.getEstado() != null && !filtro.getEstado().isBlank() && !esEstado(filtro.getEstado())) {
            return "Selecciona un estado válido.";
        }
        if (filtro.getTexto() != null && filtro.getTexto().length() > 100) {
            return "El texto de búsqueda admite como máximo 100 caracteres.";
        }
        return null;
    }

    private FilaCompra aFila(Compra c) {
        return new FilaCompra(c.getCodigo(), c.getUsuario().getNombreCompleto(), c.getUsuario().getCorreo(),
                FORMATO_TABLA.format(c.getFechaCompra().atZone(reloj.getZone())),
                FORMATO_FECHA.format(c.getHorario().getFecha()), c.getHorario().getHora().format(FORMATO_HORA),
                c.getTotal(), c.getEstado().name());
    }

    private FilaReserva aFila(ReservaSala r) {
        return new FilaReserva(r.getCodigo(), r.getUsuario().getNombreCompleto(), r.getUsuario().getCorreo(),
                r.getSala().getNombre(), FORMATO_TABLA.format(r.getFechaSolicitud().atZone(reloj.getZone())),
                FORMATO_FECHA.format(r.getFechaEvento()), r.getHoraInicio().format(FORMATO_HORA),
                r.getHoraFin().format(FORMATO_HORA), r.getNumeroAsistentes(), r.getTotal(), r.getEstado().name());
    }

    private static EnumSet<EstadoCompra> estadosCompra(FiltroHistorialDTO filtro) {
        return esEstado(filtro.getEstado()) ? EnumSet.of(EstadoCompra.valueOf(filtro.getEstado()))
                : EnumSet.allOf(EstadoCompra.class);
    }

    // Fecha inicial desde las 00:00 (incluida) hasta el comienzo del día siguiente a la final
    // (excluido), en la hora del museo: así se incluyen todas las compras del último día.
    private Instant inicio(FiltroHistorialDTO filtro) {
        LocalDate desde = filtro.getDesde() != null ? filtro.getDesde() : FECHA_MINIMA;
        return desde.atStartOfDay(reloj.getZone()).toInstant();
    }

    private Instant fin(FiltroHistorialDTO filtro) {
        LocalDate hasta = filtro.getHasta() != null ? filtro.getHasta() : FECHA_MAXIMA;
        return hasta.plusDays(1).atStartOfDay(reloj.getZone()).toInstant();
    }

    /** Texto para LIKE: se quitan los comodines %, _ y \ que escriba el usuario. */
    private static String texto(FiltroHistorialDTO filtro) {
        String texto = filtro.getTexto() == null ? "" : filtro.getTexto().strip().toLowerCase(Locale.ROOT);
        return "%" + texto.replaceAll("[%_\\\\]", "") + "%";
    }

    private static boolean esEstado(String estado) {
        return estado != null && List.of("PENDIENTE", "APROBADA", "RECHAZADA").contains(estado);
    }

    private static long numero(Object valor) {
        return valor == null ? 0 : ((Number) valor).longValue();
    }
}
