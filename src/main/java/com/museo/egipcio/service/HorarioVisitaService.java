package com.museo.egipcio.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.dto.HorarioDisponibleDTO;
import com.museo.egipcio.model.EstadoCompra;
import com.museo.egipcio.model.HorarioVisita;
import com.museo.egipcio.repository.DetalleCompraRepository;
import com.museo.egipcio.repository.HorarioVisitaRepository;

/**
 * Disponibilidad de horarios. Fórmula única para todo el sistema:
 * cupos disponibles = capacidad − entradas de compras PENDIENTES y APROBADAS.
 */
@Service
public class HorarioVisitaService {

    /** Estados que ocupan cupo. Las compras RECHAZADAS liberan sus entradas. */
    public static final Set<EstadoCompra> ESTADOS_QUE_OCUPAN = EnumSet.of(EstadoCompra.PENDIENTE, EstadoCompra.APROBADA);

    private static final Logger LOG = LoggerFactory.getLogger(HorarioVisitaService.class);
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final HorarioVisitaRepository horarioRepository;
    private final DetalleCompraRepository detalleRepository;
    private final Clock reloj;
    private final int diasDisponibles;
    private final List<LocalTime> horasBase;
    private final int capacidadBase;

    public HorarioVisitaService(
            HorarioVisitaRepository horarioRepository,
            DetalleCompraRepository detalleRepository,
            Clock reloj,
            @Value("${museo.horarios.dias:30}") int diasDisponibles,
            @Value("${museo.horarios.horas:09:00,10:00,12:00,14:00,16:00,18:00}") List<LocalTime> horasBase,
            @Value("${museo.horarios.capacidad:50}") int capacidadBase) {
        this.horarioRepository = horarioRepository;
        this.detalleRepository = detalleRepository;
        this.reloj = reloj;
        this.diasDisponibles = diasDisponibles;
        this.horasBase = List.copyOf(horasBase);
        this.capacidadBase = capacidadBase;
    }

    public LocalDate hoy() {
        return LocalDate.now(reloj);
    }

    public LocalDate ultimoDiaDisponible() {
        return hoy().plusDays(diasDisponibles - 1L);
    }

    /** Un horario ya no se puede comprar cuando su hora de ingreso llegó. */
    public boolean yaPaso(HorarioVisita horario) {
        return !LocalDateTime.of(horario.getFecha(), horario.getHora()).isAfter(LocalDateTime.now(reloj));
    }

    public int cuposDisponibles(HorarioVisita horario) {
        long ocupados = detalleRepository.sumarEntradasOcupadas(horario.getId(), ESTADOS_QUE_OCUPAN);
        return (int) Math.max(0, horario.getCapacidad() - ocupados);
    }

    @Transactional(readOnly = true)
    public List<HorarioDisponibleDTO> horariosDe(LocalDate fecha) {
        if (fecha.isBefore(hoy()) || fecha.isAfter(ultimoDiaDisponible())) {
            return List.of();
        }
        List<HorarioVisita> horarios = horarioRepository.findByFechaAndActivoTrueOrderByHora(fecha);
        Map<Long, Long> ocupados = ocupadosPorHorario(horarios);
        return horarios.stream().map(h -> {
            int cupos = (int) Math.max(0, h.getCapacidad() - ocupados.getOrDefault(h.getId(), 0L));
            boolean disponible = cupos > 0 && !yaPaso(h);
            return new HorarioDisponibleDTO(h.getId(), h.getHora().format(FORMATO_HORA), disponible ? cupos : 0, disponible);
        }).toList();
    }

    /** Fechas del rango con al menos un horario futuro y con cupos (2 consultas en total). */
    @Transactional(readOnly = true)
    public List<LocalDate> fechasDisponibles() {
        List<HorarioVisita> horarios = horarioRepository
                .findByFechaBetweenAndActivoTrueOrderByFechaAscHoraAsc(hoy(), ultimoDiaDisponible());
        Map<Long, Long> ocupados = ocupadosPorHorario(horarios);
        return horarios.stream()
                .filter(h -> !yaPaso(h) && h.getCapacidad() - ocupados.getOrDefault(h.getId(), 0L) > 0)
                .map(HorarioVisita::getFecha)
                .distinct()
                .toList();
    }

    /**
     * Crea los horarios que falten desde hoy hasta el último día del rango.
     * No duplica, no cambia capacidades ni reactiva horarios desactivados.
     */
    @Transactional
    public int generarHorariosFuturos() {
        int creados = 0;
        for (LocalDate fecha = hoy(); !fecha.isAfter(ultimoDiaDisponible()); fecha = fecha.plusDays(1)) {
            for (LocalTime hora : horasBase) {
                if (!horarioRepository.existsByFechaAndHora(fecha, hora)) {
                    horarioRepository.save(new HorarioVisita(fecha, hora, capacidadBase));
                    creados++;
                }
            }
        }
        LOG.info("Horarios de visita: {} nuevos hasta {}.", creados, ultimoDiaDisponible());
        return creados;
    }

    private Map<Long, Long> ocupadosPorHorario(List<HorarioVisita> horarios) {
        Map<Long, Long> ocupados = new HashMap<>();
        if (horarios.isEmpty()) {
            return ocupados;
        }
        List<Long> ids = horarios.stream().map(HorarioVisita::getId).toList();
        for (Object[] fila : detalleRepository.sumarEntradasOcupadasPorHorario(ids, ESTADOS_QUE_OCUPAN)) {
            ocupados.put((Long) fila[0], ((Number) fila[1]).longValue());
        }
        return ocupados;
    }
}
