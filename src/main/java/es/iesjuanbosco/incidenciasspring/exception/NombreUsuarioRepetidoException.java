package es.iesjuanbosco.incidenciasspring.exception;

public class NombreUsuarioRepetidoException extends RuntimeException {
    public NombreUsuarioRepetidoException() {
        super("El nombre de usuario ya existe.");
    }
}
