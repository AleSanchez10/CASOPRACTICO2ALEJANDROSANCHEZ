package cr.ac.cine.controllers;

import cr.ac.cine.domain.*;
import cr.ac.cine.service.CineService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final CineService cine;

    public AdminController(CineService cine) { this.cine = cine; }

    @GetMapping public String panel() { return "admin/panel"; }
    public record UsuarioForm(
            @NotBlank @Size(max = 150) String nombre,
            @NotBlank @Email @Size(max = 200) String correo,
            String clave,
            @NotBlank String rol) {
        public String getNombre() { return nombre; }
        public String getCorreo() { return correo; }
        public String getClave() { return clave; }
        public String getRol() { return rol; }
    }

    @GetMapping("/usuarios")
    public String usuarios(Model model) {
        model.addAttribute("registros", cine.usuarios());
        return "admin/usuarios";
    }

    @GetMapping({"/usuarios/nuevo", "/usuarios/{id}"})
    public String verUsuario(@PathVariable(required = false) Long id, Model model) {
        UsuarioForm datos = new UsuarioForm("", "", "", "USUARIO");
        if (id != null) {
            Usuario usuario = cine.usuario(id);
            datos = new UsuarioForm(usuario.getNombre(), usuario.getEmail(), "", usuario.getRol().getNombre());
        }
        model.addAttribute("datos", datos);
        return formularioUsuario(id, model);
    }

    @PostMapping({"/usuarios/nuevo", "/usuarios/{id}"})
    public String guardarUsuario(@PathVariable(required = false) Long id,
            @Valid @ModelAttribute("datos") UsuarioForm datos, BindingResult errores, Model model, RedirectAttributes aviso) {
        if (errores.hasErrors()) return formularioUsuario(id, model);
        try {
            cine.guardarUsuario(id, datos.nombre(), datos.correo(), datos.clave() == null ? "" : datos.clave(), datos.rol());
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return formularioUsuario(id, model);
        } catch (DataIntegrityViolationException e) {
            model.addAttribute("error", "Ya existe un registro con esos datos.");
            return formularioUsuario(id, model);
        }
        aviso.addFlashAttribute("mensaje", "Cambios guardados.");
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/desactivar")
    public String desactivarUsuario(@PathVariable Long id, RedirectAttributes aviso) {
        cine.desactivarUsuario(id);
        aviso.addFlashAttribute("mensaje", "Registro desactivado.");
        return "redirect:/admin/usuarios";
    }

    private String formularioUsuario(Long id, Model model) {
        model.addAttribute("id", id);
        model.addAttribute("opciones", cine.roles());
        return "admin/usuarios-form";
    }

    public record PeliculaForm(
            @NotBlank @Size(max = 150) String titulo,
            @NotBlank @Size(max = 80) String genero,
            @NotNull @Min(1) @Max(65535) Integer duracion,
            @NotBlank @Size(max = 1000) String sinopsis) {
        public String getTitulo() { return titulo; }
        public String getGenero() { return genero; }
        public Integer getDuracion() { return duracion; }
        public String getSinopsis() { return sinopsis; }
    }

    @GetMapping("/peliculas")
    public String peliculas(Model model) {
        model.addAttribute("registros", cine.peliculas());
        return "admin/peliculas";
    }

    @GetMapping({"/peliculas/nuevo", "/peliculas/{id}"})
    public String verPelicula(@PathVariable(required = false) Long id, Model model) {
        PeliculaForm datos = new PeliculaForm("", "", null, "");
        if (id != null) {
            Pelicula pelicula = cine.pelicula(id);
            datos = new PeliculaForm(pelicula.getTitulo(), pelicula.getGenero(), pelicula.getDuracionMin(), pelicula.getSinopsis());
        }
        model.addAttribute("datos", datos);
        return formularioPelicula(id, model);
    }

    @PostMapping({"/peliculas/nuevo", "/peliculas/{id}"})
    public String guardarPelicula(@PathVariable(required = false) Long id,
            @Valid @ModelAttribute("datos") PeliculaForm datos, BindingResult errores, Model model, RedirectAttributes aviso) {
        if (errores.hasErrors()) return formularioPelicula(id, model);
        try {
            cine.guardarPelicula(id, datos.titulo(), datos.genero(), datos.duracion(), datos.sinopsis());
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return formularioPelicula(id, model);
        } catch (DataIntegrityViolationException e) {
            model.addAttribute("error", "Ya existe un registro con esos datos.");
            return formularioPelicula(id, model);
        }
        aviso.addFlashAttribute("mensaje", "Cambios guardados.");
        return "redirect:/admin/peliculas";
    }

    @PostMapping("/peliculas/{id}/desactivar")
    public String desactivarPelicula(@PathVariable Long id, RedirectAttributes aviso) {
        cine.desactivarPelicula(id);
        aviso.addFlashAttribute("mensaje", "Registro desactivado.");
        return "redirect:/admin/peliculas";
    }

    private String formularioPelicula(Long id, Model model) {
        model.addAttribute("id", id);
        return "admin/peliculas-form";
    }

    public record FuncionForm(
            @NotNull Long peliculaId,
            @NotBlank @Size(max = 50) String sala,
            @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fecha,
            @NotNull @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal precio,
            @NotNull @Min(1) @Max(65535) Integer capacidad) {
        public Long getPeliculaId() { return peliculaId; }
        public String getSala() { return sala; }
        public LocalDateTime getFecha() { return fecha; }
        public BigDecimal getPrecio() { return precio; }
        public Integer getCapacidad() { return capacidad; }
    }

    @GetMapping("/funciones")
    public String funciones(Model model) {
        model.addAttribute("registros", cine.funciones());
        return "admin/funciones";
    }

    @GetMapping({"/funciones/nuevo", "/funciones/{id}"})
    public String verFuncion(@PathVariable(required = false) Long id, Model model) {
        FuncionForm datos = new FuncionForm(null, "", null, null, null);
        if (id != null) {
            Funcion funcion = cine.funcion(id);
            datos = new FuncionForm(funcion.getPelicula().getId(), funcion.getSala(), funcion.getFechaHora(), funcion.getPrecio(), funcion.getCapacidad());
        }
        model.addAttribute("datos", datos);
        return formularioFuncion(id, model);
    }

    @PostMapping({"/funciones/nuevo", "/funciones/{id}"})
    public String guardarFuncion(@PathVariable(required = false) Long id,
            @Valid @ModelAttribute("datos") FuncionForm datos, BindingResult errores, Model model, RedirectAttributes aviso) {
        if (errores.hasErrors()) return formularioFuncion(id, model);
        try {
            cine.guardarFuncion(id, datos.peliculaId(), datos.sala(), datos.fecha(), datos.precio(), datos.capacidad());
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return formularioFuncion(id, model);
        } catch (DataIntegrityViolationException e) {
            model.addAttribute("error", "Ya existe un registro con esos datos.");
            return formularioFuncion(id, model);
        }
        aviso.addFlashAttribute("mensaje", "Cambios guardados.");
        return "redirect:/admin/funciones";
    }

    @PostMapping("/funciones/{id}/desactivar")
    public String desactivarFuncion(@PathVariable Long id, RedirectAttributes aviso) {
        cine.desactivarFuncion(id);
        aviso.addFlashAttribute("mensaje", "Registro desactivado.");
        return "redirect:/admin/funciones";
    }

    private String formularioFuncion(Long id, Model model) {
        model.addAttribute("id", id);
        model.addAttribute("opciones", cine.peliculas());
        return "admin/funciones-form";
    }

}
