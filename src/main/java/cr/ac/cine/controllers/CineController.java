package cr.ac.cine.controllers;

import cr.ac.cine.service.CineService;
import cr.ac.cine.domain.Reserva;
import cr.ac.cine.repository.UsuarioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.*;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class CineController {
    private final CineService cine;
    private final UsuarioRepository usuarios;

    public CineController(CineService cine, UsuarioRepository usuarios) {
        this.cine = cine;
        this.usuarios = usuarios;
    }

    public record Registro(@NotBlank @Size(max = 150) String nombre,
            @NotBlank @Email @Size(max = 200) String correo,
            @NotBlank @Size(min = 8, max = 72) String clave) {
        public String getNombre() { return nombre; }
        public String getCorreo() { return correo; }
        public String getClave() { return clave; }
    }

    public record Contacto(@NotBlank @Size(max = 150) String nombre,
            @NotBlank @Email @Size(max = 200) String correo,
            @NotBlank @Size(max = 1000) String mensaje) {
        public String getNombre() { return nombre; }
        public String getCorreo() { return correo; }
        public String getMensaje() { return mensaje; }
    }

    @GetMapping("/") public String inicio() { return "inicio"; }
    @GetMapping("/login") public String login() { return "login"; }

    @GetMapping("/cartelera")
    public String cartelera(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "") String genero, @RequestParam(defaultValue = "") String titulo, Model model) {
        try {
            model.addAttribute("funciones", cine.cartelera(desde, hasta, genero, titulo));
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("funciones", List.of());
        }
        return "cartelera";
    }

    @GetMapping("/registro")
    public String registro(Model model) {
        model.addAttribute("datos", new Registro("", "", ""));
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("datos") Registro datos, BindingResult errores,
            Model model, RedirectAttributes aviso) {
        if (errores.hasErrors()) return "registro";
        try {
            cine.registrar(datos.nombre(), datos.correo(), datos.clave());
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return "registro";
        } catch (DataIntegrityViolationException e) {
            model.addAttribute("error", "Ese correo ya está registrado.");
            return "registro";
        }
        aviso.addFlashAttribute("mensaje", "Cuenta creada. Ya podés iniciar sesión.");
        return "redirect:/login";
    }

    @GetMapping("/contacto")
    public String contacto(Model model) {
        model.addAttribute("datos", new Contacto("", "", ""));
        return "contacto";
    }

    @PostMapping("/contacto")
    public String contactar(@Valid @ModelAttribute("datos") Contacto datos, BindingResult errores, RedirectAttributes aviso) {
        if (errores.hasErrors()) return "contacto";
        aviso.addFlashAttribute("mensaje", "Gracias, " + datos.nombre().strip() + ". Recibimos tu mensaje.");
        return "redirect:/contacto";
    }

    @GetMapping("/reservas")
    public String reservas(Principal principal, Model model) {
        model.addAttribute("reservas", cine.reservas(usuarioId(principal)));
        return "reservas";
    }

    @GetMapping("/reservas/{id}")
    public String detalle(@PathVariable Long id, Principal principal, Model model) {
        Reserva reserva = cine.reserva(id, usuarioId(principal));
        model.addAttribute("reserva", reserva);
        model.addAttribute("cancelable", "CONFIRMADA".equals(reserva.getEstado()) &&
                reserva.getFuncion().getFechaHora().isAfter(LocalDateTime.now(ZoneId.of("America/Costa_Rica"))));
        return "reserva";
    }

    @PostMapping("/reservas")
    public String reservar(@RequestParam Long funcionId, @RequestParam int cantidad, Principal principal, RedirectAttributes aviso) {
        try {
            cine.reservar(funcionId, usuarioId(principal), cantidad);
            aviso.addFlashAttribute("mensaje", "Reserva confirmada.");
            return "redirect:/reservas";
        } catch (IllegalArgumentException e) {
            aviso.addFlashAttribute("error", e.getMessage());
            return "redirect:/cartelera";
        }
    }

    @PostMapping("/reservas/{id}/cancelar")
    public String cancelar(@PathVariable Long id, Principal principal, RedirectAttributes aviso) {
        try {
            cine.cancelar(id, usuarioId(principal));
            aviso.addFlashAttribute("mensaje", "Reserva cancelada.");
        } catch (IllegalArgumentException e) {
            aviso.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/reservas/" + id;
    }

    private Long usuarioId(Principal principal) {
        return usuarios.findByEmailIgnoreCase(principal.getName())
                .filter(u -> u.isActivo() && "USUARIO".equals(u.getRol().getNombre()))
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN, "Cuenta sin acceso")).getId();
    }
}
