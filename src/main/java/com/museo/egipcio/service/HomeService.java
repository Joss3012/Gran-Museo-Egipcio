package com.museo.egipcio.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.model.Exposicion;
import com.museo.egipcio.model.InformacionMuseo;
import com.museo.egipcio.model.ServicioMuseo;
import com.museo.egipcio.model.TipoExposicion;
import com.museo.egipcio.repository.ExposicionRepository;
import com.museo.egipcio.repository.InformacionMuseoRepository;
import com.museo.egipcio.repository.ServicioMuseoRepository;

/** Contenidos del Home leídos desde PostgreSQL (los administra el empleado). */
@Service
public class HomeService {

    private final ExposicionRepository exposicionRepository;
    private final ServicioMuseoRepository servicioRepository;
    private final InformacionMuseoRepository informacionRepository;
    private final Clock reloj;

    public HomeService(ExposicionRepository exposicionRepository, ServicioMuseoRepository servicioRepository,
            InformacionMuseoRepository informacionRepository, Clock reloj) {
        this.exposicionRepository = exposicionRepository;
        this.servicioRepository = servicioRepository;
        this.informacionRepository = informacionRepository;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public List<Exposicion> obtenerExposicionesTemporales() {
        return exposicionRepository.publicadas(TipoExposicion.TEMPORAL, LocalDate.now(reloj));
    }

    @Transactional(readOnly = true)
    public List<Exposicion> obtenerExposicionesPermanentes() {
        return exposicionRepository.publicadas(TipoExposicion.PERMANENTE, LocalDate.now(reloj));
    }

    @Transactional(readOnly = true)
    public List<ServicioMuseo> obtenerServicios() {
        return servicioRepository.findByActivoTrueOrderByOrdenVisualizacionAscNombreAsc();
    }

    @Transactional(readOnly = true)
    public List<InformacionMuseo> obtenerInformacion() {
        return informacionRepository.findByActivoTrueOrderByOrdenVisualizacionAsc();
    }
}
