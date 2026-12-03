# Cine Luciérnaga

Aplicación web para consultar la cartelera, reservar entradas y administrar películas, funciones y usuarios.

## Requisitos

- JDK 17 o superior.
- Apache NetBeans, o Maven 3.6.3 o superior para usar la terminal.
- MySQL Server 8.0 o superior. MySQL Workbench sirve para importar el script.
- Internet en la primera compilación para que Maven descargue las dependencias. Bootstrap y el tráiler usan recursos externos.

## Base de datos

1. Abrí MySQL Workbench y conectate con una cuenta con permiso para crear el esquema `cine`.
2. Abrí `cine.sql` con **File > Open SQL Script**. Ejecutá el script completo una vez en un servidor donde el esquema todavía no exista.
3. Si aparece el error 1044 con `usuario_practica`, importá con una cuenta administradora o pedí al administrador acceso al esquema. Para ejecutar la aplicación, el usuario configurado necesita SELECT, INSERT y UPDATE sobre `cine`.
4. Configurá el usuario y la contraseña de MySQL como variables de entorno antes de abrir NetBeans. Ejemplo en PowerShell:

   ```powershell
   $env:CINE_DB_USER = 'tu_usuario_mysql'
   $env:CINE_DB_PASSWORD = Read-Host 'Contraseña de MySQL' -MaskInput
   ```

   Abrí NetBeans desde esa misma consola o configurá las variables para el usuario de Windows y reiniciá el IDE. La URL de base de datos predeterminada es `jdbc:mysql://localhost:3306/cine`. Podés cambiarla con `CINE_DB_URL`.

## Ejecutar

Abrí la carpeta que contiene `pom.xml` desde **File > Open Project**. Ejecutá `CineApplication.java` con **Run File**, o usá:

```powershell
mvn spring-boot:run
```

Ingresá a [localhost:93](http://localhost:93). Hibernate usa `validate` para comprobar el esquema.

## Cuentas de prueba locales

| Rol | Correo | Contraseña |
| --- | --- | --- |
| ADMIN | admin@cine.example | Cine2026! |
| USUARIO | usuario@cine.example | Cine2026! |

## Cómo se guarda una reserva

1. El formulario de Cartelera envía la función y la cantidad al controlador.
2. El servicio revisa que la función siga disponible y calcula cuántos cupos quedan.
3. El repositorio guarda la reserva en MySQL. Si la cancelás, el estado cambia a CANCELADA y las entradas vuelven a estar disponibles.

## Recorrido de prueba

1. En Cartelera, buscá `bosque` como título, `Aventura` como género o filtrá por las fechas del SQL.
2. Registrá un correo nuevo e iniciá sesión. Reservá dos entradas y abrí **Mis reservas**. Cancelá la reserva y comprobá que el estado cambia y el cupo se libera.
3. Usá el segundo usuario para comprobar que recibe 404 si intenta abrir una reserva ajena por su URL.
4. Entrá como ADMIN y probá crear, consultar, editar y desactivar usuarios, películas y funciones. Las funciones desactivadas dejan de aparecer en Cartelera. Las reservas anteriores se conservan.
5. Completá Contacto para ver la validación y la confirmación en pantalla. El formulario es una simulación local.
6. Para probar el cupo simultáneo, creá una función con capacidad 1 e intentá reservar su única entrada desde dos sesiones. Solo una solicitud debe quedar confirmada.

El servicio bloquea la fila de la función dentro de la transacción antes de calcular el cupo. Las cancelaciones y los cambios de capacidad toman el mismo bloqueo.

## Historial de Git

```powershell
git log --oneline -2
```

Para publicar, creá un repositorio público vacío llamado `EJERCICIOPRACTICO2_ALEJANDRO` en tu cuenta de GitHub. Desde la carpeta extraída, reemplazá `TU_USUARIO` y ejecutá:

```powershell
git remote add origin https://github.com/TU_USUARIO/EJERCICIOPRACTICO2_ALEJANDRO.git
git push -u origin main
```

Entregá la URL del repositorio según el enunciado.
