package cl.ipss.practicas.service;

import java.util.List;

import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.auditoria.Revision;
import cl.ipss.practicas.dto.CambioPractica;
import cl.ipss.practicas.model.Practica;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;

/**
 * Consulta el historial de cambios que guarda Hibernate Envers (tabla practicas_historial + revisiones).
 * Solo el profesor puede verlo.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@PreAuthorize("hasRole('PROFESOR')")
public class AuditoriaService {

    private final EntityManager entityManager;

    /** Todas las versiones de una práctica, de la más antigua a la más reciente. */
    public List<CambioPractica> historialDe(Long practicaId) {
        AuditReader reader = AuditReaderFactory.get(entityManager);
        List<?> filas = reader.createQuery()
                .forRevisionsOfEntity(Practica.class, false, true)
                .add(AuditEntity.id().eq(practicaId))
                .addOrder(AuditEntity.revisionNumber().asc())
                .getResultList();
        return filas.stream().map(fila -> aCambio((Object[]) fila)).toList();
    }

    /** Los últimos cambios hechos en cualquier práctica (incluidas las eliminadas). */
    public List<CambioPractica> ultimosCambios(int cantidad) {
        AuditReader reader = AuditReaderFactory.get(entityManager);
        List<?> filas = reader.createQuery()
                .forRevisionsOfEntity(Practica.class, false, true)
                .addOrder(AuditEntity.revisionNumber().desc())
                .setMaxResults(cantidad)
                .getResultList();
        return filas.stream().map(fila -> aCambio((Object[]) fila)).toList();
    }

    /** Cada fila de Envers trae: [0] la práctica como quedó, [1] la revisión, [2] el tipo de cambio. */
    private CambioPractica aCambio(Object[] fila) {
        Practica p = (Practica) fila[0];
        Revision revision = (Revision) fila[1];
        RevisionType tipo = (RevisionType) fila[2];
        return new CambioPractica(
                revision.getId(),
                revision.getFecha(),
                revision.getUsuario(),
                describir(tipo),
                p.getId(),
                p.getEstudiante() != null ? p.getEstudiante().getNombreCompleto() : "-",
                p.getEmpresa() != null ? p.getEmpresa().getNombre() : "-",
                p.getProfesorSupervisor() != null ? p.getProfesorSupervisor().getNombreCompleto() : "-",
                p.getFechaInicio(),
                p.getFechaTermino(),
                resumir(p.getDescripcionActividades()));
    }

    private static String describir(RevisionType tipo) {
        return switch (tipo) {
            case ADD -> "Creación";
            case MOD -> "Modificación";
            case DEL -> "Eliminación";
        };
    }

    private static String resumir(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.length() > 90 ? texto.substring(0, 90) + "…" : texto;
    }
}
