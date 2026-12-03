package cr.ac.cine.serviceimpl;

import cr.ac.cine.domain.*;
import cr.ac.cine.repository.*;
import cr.ac.cine.service.CineService;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class CineServiceImpl implements CineService {
    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final PeliculaRepository peliculas;
    private final FuncionRepository funciones;
    private final ReservaRepository reservas;
    private final PasswordEncoder encoder;

    public CineServiceImpl(UsuarioRepository usuarios, RolRepository roles, PeliculaRepository peliculas,
            FuncionRepository funciones, ReservaRepository reservas, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.peliculas = peliculas;
        this.funciones = funciones;
        this.reservas = reservas;
        this.encoder = encoder;
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(ZoneId.of("America/Costa_Rica"));
    }

    public List<Funcion> cartelera(LocalDate desde, LocalDate hasta, String genero, String titulo) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha inicial debe ser anterior o igual a la final.");
        }
        LocalDateTime inicio = desde == null ? ahora() : desde.atStartOfDay();
        LocalDateTime fin = hasta == null ? LocalDate.of(9999, 12, 31).atStartOfDay() : hasta.plusDays(1).atStartOfDay();
        return funciones.cartelera(ahora(), inicio, fin, "%" + genero.strip() + "%", "%" + titulo.strip() + "%");
    }

    public List<Usuario> usuarios() { return usuarios.findAll(); }
    public List<Pelicula> peliculas() { return peliculas.findAll(); }
    public List<Funcion> funciones() { return funciones.findAll(); }
    public List<Rol> roles() { return roles.findAll(); }

    public Usuario usuario(Long id) { return usuarios.findById(id).orElseThrow(this::noEncontrado); }
    public Pelicula pelicula(Long id) { return peliculas.findById(id).orElseThrow(this::noEncontrado); }
    public Funcion funcion(Long id) { return funciones.findById(id).orElseThrow(this::noEncontrado); }

    @Transactional
    public void registrar(String nombre, String correo, String clave) {
        guardarUsuario(null, nombre, correo, clave, "USUARIO");
    }

    @Transactional
    public void guardarUsuario(Long id, String nombre, String correo, String clave, String rol) {
        Usuario cuenta = id == null ? new Usuario() : usuario(id);
        String email = correo.strip().toLowerCase(Locale.ROOT);
        usuarios.findByEmailIgnoreCase(email).ifPresent(otra -> {
            if (!otra.getId().equals(id)) throw new IllegalArgumentException("Ese correo ya está registrado.");
        });
        if (id == null || !clave.isBlank()) {
            if (clave.length() < 8 || clave.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
                throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres y hasta 72 bytes.");
            }
            cuenta.setPassword(encoder.encode(clave));
        }
        cuenta.setNombre(nombre.strip());
        cuenta.setEmail(email);
        cuenta.setRol(roles.findByNombre(rol).orElseThrow(() -> new IllegalArgumentException("Elegí un rol válido.")));
        if (id == null) cuenta.setActivo(true);
        usuarios.save(cuenta);
    }

    @Transactional
    public void guardarPelicula(Long id, String titulo, String genero, int duracion, String sinopsis) {
        Pelicula pelicula = id == null ? new Pelicula() : pelicula(id);
        pelicula.setTitulo(titulo.strip());
        pelicula.setGenero(genero.strip());
        pelicula.setDuracionMin(duracion);
        pelicula.setSinopsis(sinopsis.strip());
        if (id == null) pelicula.setActiva(true);
        peliculas.save(pelicula);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void guardarFuncion(Long id, Long peliculaId, String sala, LocalDateTime fecha, BigDecimal precio, int capacidad) {
        Funcion funcion = id == null ? new Funcion() : bloquearFuncion(id);
        if (funciones.existsBySalaIgnoreCaseAndFechaHoraAndIdNot(sala.strip(), fecha, id == null ? 0L : id)) {
            throw new IllegalArgumentException("Ya hay una función en esa sala a esa hora.");
        }
        if (id != null && reservas.existsByFuncionId(id)) {
            if (!funcion.getPelicula().getId().equals(peliculaId) || !funcion.getSala().equals(sala.strip())
                    || !funcion.getFechaHora().equals(fecha) || funcion.getPrecio().compareTo(precio) != 0) {
                throw new IllegalArgumentException("La película, sala, horario y precio se conservan cuando ya hay reservas.");
            }
            if (capacidad < reservas.entradasConfirmadas(id)) {
                throw new IllegalArgumentException("La capacidad es menor que la cantidad de entradas confirmadas.");
            }
        }
        funcion.setPelicula(pelicula(peliculaId));
        funcion.setSala(sala.strip());
        funcion.setFechaHora(fecha);
        funcion.setPrecio(precio);
        funcion.setCapacidad(capacidad);
        if (id == null) funcion.setActiva(true);
        funciones.save(funcion);
    }

    @Transactional
    public void desactivarUsuario(Long id) { usuario(id).setActivo(false); }

    @Transactional
    public void desactivarPelicula(Long id) { pelicula(id).setActiva(false); }

    @Transactional
    public void desactivarFuncion(Long id) { bloquearFuncion(id).setActiva(false); }

    public List<Reserva> reservas(Long usuarioId) { return reservas.findByUsuarioIdOrderByFechaCreacionDesc(usuarioId); }

    public Reserva reserva(Long id, Long usuarioId) {
        return reservas.findByIdAndUsuarioId(id, usuarioId).orElseThrow(this::noEncontrado);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void reservar(Long funcionId, Long usuarioId, int cantidad) {
        if (cantidad <= 0) throw new IllegalArgumentException("Ingresá una cantidad positiva.");
        // El bloqueo se conserva hasta guardar la reserva y cerrar la transacción.
        Funcion funcion = bloquearFuncion(funcionId);
        if (!funcion.isActiva() || !funcion.getPelicula().isActiva() || !funcion.getFechaHora().isAfter(ahora())) {
            throw new IllegalArgumentException("Esta función ya no está disponible.");
        }
        if (cantidad > funcion.getCapacidad() - reservas.entradasConfirmadas(funcionId)) {
            throw new IllegalArgumentException("No hay suficientes entradas disponibles.");
        }
        Reserva reserva = new Reserva();
        reserva.setFuncion(funcion);
        reserva.setUsuario(usuario(usuarioId));
        reserva.setCantidad(cantidad);
        reserva.setEstado("CONFIRMADA");
        reserva.setFechaCreacion(Instant.now());
        reservas.save(reserva);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cancelar(Long id, Long usuarioId) {
        Long funcionId = reservas.buscarFuncionDeReserva(id, usuarioId).orElseThrow(this::noEncontrado);
        Funcion funcion = bloquearFuncion(funcionId);
        // La cancelación también bloquea la función para coordinarse con las reservas nuevas.
        Reserva reserva = reserva(id, usuarioId);
        if (!"CONFIRMADA".equals(reserva.getEstado()) || !funcion.getFechaHora().isAfter(ahora())) {
            throw new IllegalArgumentException("Esta reserva ya no se puede cancelar.");
        }
        reserva.setEstado("CANCELADA");
    }

    private Funcion bloquearFuncion(Long id) { return funciones.bloquear(id).orElseThrow(this::noEncontrado); }

    private ResponseStatusException noEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro no encontrado");
    }
}
