package cl.ipss.practicas.auditoria;

import org.hibernate.envers.RevisionListener;

import cl.ipss.practicas.config.UsuarioActual;

/** Envers llama a este método cada vez que crea una revisión: le agrega el usuario que inició sesión. */
public class UsuarioRevisionListener implements RevisionListener {

    @Override
    public void newRevision(Object revisionEntity) {
        ((Revision) revisionEntity).setUsuario(UsuarioActual.nombre());
    }
}
