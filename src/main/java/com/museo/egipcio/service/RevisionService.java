package com.museo.egipcio.service;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.model.AccionBitacora;
import com.museo.egipcio.model.Compra;
import com.museo.egipcio.model.EstadoCompra;
import com.museo.egipcio.model.EstadoReserva;
import com.museo.egipcio.model.HorarioVisita;
import com.museo.egipcio.model.ReservaSala;
import com.museo.egipcio.model.Sala;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.CompraRepository;
import com.museo.egipcio.repository.HorarioVisitaRepository;
import com.museo.egipcio.repository.ReservaSalaRepository;
import com.museo.egipcio.repository.SalaRepository;
import com.museo.egipcio.service.CompraService.CompraNoEncontradaException;
import com.museo.egipcio.service.ReservaService.ReservaNoEncontradaException;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Aprobación y rechazo de compras y reservas por el ADMINISTRADOR.
 *
 * Máquina de estados: solo PENDIENTE → APROBADA o PENDIENTE → RECHAZADA; una
 * decisión es definitiva. Disponibilidad: PENDIENTE y APROBADA ocupan, RECHAZADA
 * libera; como se calcula a partir del estado, aprobar no vuelve a ocupar nada.
 *
 * Concurrencia: se bloquea primero el horario (o la sala) y después la solicitud,
 * el mismo orden que al crearla. Tras obtener los bloqueos se vuelve a comprobar
 * que siga PENDIENTE: si otro administrador ya decidió, esta operación se rechaza.
 */
@Service
public class RevisionService {

    public static final int MAX_OBSERVACION = 500;

    private final CompraRepository compraRepository;
    private final HorarioVisitaRepository horarioRepository;
    private final ReservaSalaRepository reservaRepository;
    private final SalaRepository salaRepository;
    private final AdminService adminService;
    private final BitacoraService bitacoraService;
    private final Clock reloj;

    public RevisionService(CompraRepository compraRepository, HorarioVisitaRepository horarioRepository,
            ReservaSalaRepository reservaRepository, SalaRepository salaRepository, AdminService adminService,
            BitacoraService bitacoraService, Clock reloj) {
        this.compraRepository = compraRepository;
        this.horarioRepository = horarioRepository;
        this.reservaRepository = reservaRepository;
        this.salaRepository = salaRepository;
        this.adminService = adminService;
        this.bitacoraService = bitacoraService;
        this.reloj = reloj;
    }

    // ---------- Compras ----------

    @Transactional
    public void aprobarCompra(String codigo, String observacion, String correoAdmin, HttpServletRequest request) {
        revisarCompra(codigo, EstadoCompra.APROBADA, observacion, correoAdmin, request);
    }

    @Transactional
    public void rechazarCompra(String codigo, String observacion, String correoAdmin, HttpServletRequest request) {
        revisarCompra(codigo, EstadoCompra.RECHAZADA, observacion, correoAdmin, request);
    }

    private void revisarCompra(String codigo, EstadoCompra decision, String observacion, String correoAdmin,
            HttpServletRequest request) {
        Usuario admin = adminService.adminActivo(correoAdmin);
        String nota = validarObservacion(observacion, decision == EstadoCompra.RECHAZADA);

        // 1) bloquear el horario y 2) bloquear la compra (mismo orden que CompraService).
        Long horarioId = compraRepository.horarioIdDe(codigo).orElseThrow(CompraNoEncontradaException::new);
        HorarioVisita horario = horarioRepository.bloquearPorId(horarioId).orElseThrow(CompraNoEncontradaException::new);
        Compra compra = compraRepository.bloquearPorCodigo(codigo).orElseThrow(CompraNoEncontradaException::new);

        if (compra.getEstado() != EstadoCompra.PENDIENTE) {
            throw new ReglaNegocioException("Esta solicitud ya fue revisada (estado actual: " + compra.getEstado() + ").");
        }
        if (decision == EstadoCompra.APROBADA
                && !LocalDateTime.of(horario.getFecha(), horario.getHora()).isAfter(LocalDateTime.now(reloj))) {
            throw new ReglaNegocioException("La fecha de visita ha transcurrido y no puede aprobarse. Puedes rechazarla.");
        }

        compra.registrarRevision(decision, admin, nota);
        bitacoraService.registrar(admin,
                decision == EstadoCompra.APROBADA ? AccionBitacora.COMPRA_TICKET_APROBADA : AccionBitacora.COMPRA_TICKET_RECHAZADA,
                "Compra " + codigo + (decision == EstadoCompra.APROBADA ? " aprobada" : " rechazada")
                        + ". Estado anterior PENDIENTE; estado nuevo " + decision + ". Cliente: " + compra.getUsuario().getCorreo(),
                request);
    }

    // ---------- Reservas ----------

    @Transactional
    public void aprobarReserva(String codigo, String observacion, String correoAdmin, HttpServletRequest request) {
        revisarReserva(codigo, EstadoReserva.APROBADA, observacion, correoAdmin, request);
    }

    @Transactional
    public void rechazarReserva(String codigo, String observacion, String correoAdmin, HttpServletRequest request) {
        revisarReserva(codigo, EstadoReserva.RECHAZADA, observacion, correoAdmin, request);
    }

    private void revisarReserva(String codigo, EstadoReserva decision, String observacion, String correoAdmin,
            HttpServletRequest request) {
        Usuario admin = adminService.adminActivo(correoAdmin);
        String nota = validarObservacion(observacion, decision == EstadoReserva.RECHAZADA);

        // 1) bloquear la sala y 2) bloquear la reserva (mismo orden que ReservaService y el CRUD de salas).
        Long salaId = reservaRepository.salaIdDe(codigo).orElseThrow(ReservaNoEncontradaException::new);
        Sala sala = salaRepository.bloquearPorId(salaId).orElseThrow(ReservaNoEncontradaException::new);
        ReservaSala reserva = reservaRepository.bloquearPorCodigo(codigo).orElseThrow(ReservaNoEncontradaException::new);

        if (reserva.getEstado() != EstadoReserva.PENDIENTE) {
            throw new ReglaNegocioException("Esta solicitud ya fue revisada (estado actual: " + reserva.getEstado() + ").");
        }
        if (decision == EstadoReserva.APROBADA) {
            validarAprobacion(reserva, sala);
        }

        reserva.registrarRevision(decision, admin, nota);
        bitacoraService.registrar(admin,
                decision == EstadoReserva.APROBADA ? AccionBitacora.RESERVA_SALA_APROBADA : AccionBitacora.RESERVA_SALA_RECHAZADA,
                "Reserva " + codigo + (decision == EstadoReserva.APROBADA ? " aprobada" : " rechazada")
                        + ". Estado anterior PENDIENTE; estado nuevo " + decision + ". Cliente: " + reserva.getUsuario().getCorreo(),
                request);
    }

    /** Antes de aprobar: evento futuro, sala activa, capacidad, horario y sin cruces (sin contar la propia reserva). */
    private void validarAprobacion(ReservaSala reserva, Sala sala) {
        if (!LocalDateTime.of(reserva.getFechaEvento(), reserva.getHoraInicio()).isAfter(LocalDateTime.now(reloj))) {
            throw new ReglaNegocioException("El evento ya comenzó o la fecha transcurrió; no puede aprobarse. Puedes rechazarla.");
        }
        if (!sala.isActivo()) {
            throw new ReglaNegocioException("La sala está desactivada; no puede aprobarse la reserva.");
        }
        if (reserva.getNumeroAsistentes() > sala.getCapacidad()) {
            throw new ReglaNegocioException("La sala ya no tiene capacidad para " + reserva.getNumeroAsistentes() + " asistentes.");
        }
        if (reserva.getHoraInicio().isBefore(sala.getHoraApertura()) || reserva.getHoraFin().isAfter(sala.getHoraCierre())) {
            throw new ReglaNegocioException("El horario de la reserva ya no es compatible con el horario de la sala.");
        }
        if (reservaRepository.contarSuperpuestasExcepto(reserva.getId(), sala.getId(), reserva.getFechaEvento(),
                reserva.getHoraInicio(), reserva.getHoraFin(), ReservaService.ESTADOS_QUE_OCUPAN) > 0) {
            throw new ReglaNegocioException("Existe otra reserva activa que se cruza con este horario.");
        }
    }

    /** Observación opcional al aprobar y obligatoria al rechazar (se muestra al cliente). */
    private static String validarObservacion(String observacion, boolean obligatoria) {
        String texto = observacion == null ? "" : observacion.strip();
        if (obligatoria && texto.isEmpty()) {
            throw new ReglaNegocioException("Escribe el motivo del rechazo: el cliente podrá leerlo.");
        }
        if (texto.length() > MAX_OBSERVACION) {
            throw new ReglaNegocioException("La observación admite como máximo " + MAX_OBSERVACION + " caracteres.");
        }
        return texto.isEmpty() ? null : texto;
    }
}
