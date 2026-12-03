package cr.ac.cine.service;

import cr.ac.cine.domain.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;

public interface CineService {
    List<Funcion> cartelera(LocalDate desde, LocalDate hasta, String genero, String titulo);
    List<Usuario> usuarios();
    List<Pelicula> peliculas();
    List<Funcion> funciones();
    List<Rol> roles();
    Usuario usuario(Long id);
    Pelicula pelicula(Long id);
    Funcion funcion(Long id);
    void guardarUsuario(Long id, String nombre, String correo, String clave, String rol);
    void registrar(String nombre, String correo, String clave);
    void guardarPelicula(Long id, String titulo, String genero, int duracion, String sinopsis);
    void guardarFuncion(Long id, Long peliculaId, String sala, LocalDateTime fecha, BigDecimal precio, int capacidad);
    void desactivarUsuario(Long id);
    void desactivarPelicula(Long id);
    void desactivarFuncion(Long id);
    List<Reserva> reservas(Long usuarioId);
    Reserva reserva(Long id, Long usuarioId);
    void reservar(Long funcionId, Long usuarioId, int cantidad);
    void cancelar(Long id, Long usuarioId);
}
