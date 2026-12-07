# Módulo 7: Perfil del Alumno

- **Estado:** ✅ Foto de perfil (DEC-048), datos del SIIA y "Seguridad de la Cuenta" con el diseño del portal (DEC-047, DEC-049, DEC-050): el NIP y, desde la app 2.6, la contraseña se cambian en la app. ⏳ Falta probar ambos cambios con una cuenta real. El perfil anterior (correo de recuperación y cambio de contraseña de la cuenta propia, DEC-027) se quitó con el backend.
- **Ruta en App:** `Routes.PERFIL_ALUMNO` (botón "Mi perfil" en Inicio)
- **Relacionado con:** [[MAPA_PROYECTO]], [[2FA_Login]], [[API_SIIA_Oficial]]

---

## Qué tiene

| Sección | Contenido |
|---|---|
| Encabezado | Foto, nombre completo, matrícula y carrera (`area` del SIIA) |
| Foto de perfil | Tocar la foto o la cámara abre el selector de Android. Con foto, un menú deja cambiarla o quitarla. **Solo existe en ese teléfono**: la API no permite subirla. Es por cuenta y cerrar sesión no la borra |
| Datos | Correo institucional. Solo lectura: si algo está mal, se corrige en Servicios Escolares |
| Seguridad de la Cuenta | Selector Ver todo / Solo contraseña / Solo NIP |
| Contraseña de Acceso | Contraseña actual + nueva + confirmación (mínimo 6 caracteres, distinta de la actual). Valida antes los datos y llama a `cambiar-password.ashx` con usuario y contraseña actual, sin Bearer (DEC-050). La sesión sigue con el mismo token. El cambio también aplica en el portal |
| NIP de Seguridad | Contraseña actual + nuevo + confirmación; el NIP actual es opcional ("Si ya cuentas con uno"). Valida antes los datos y llama a `cambio-nip.ashx` con usuario y contraseña. Adopta el token renovado que devuelve el SIIA. El cambio también aplica en el portal |
| Cerrar sesión | Borra la sesión del teléfono y vuelve al login |

Un 401 al cambiar el NIP o la contraseña **no** cierra la sesión: significa contraseña o NIP actual incorrecto; se muestra el mensaje del SIIA.

Los secretos solo viven en la pantalla mientras se escriben; al cambiar el NIP o la contraseña se limpian.

## Archivos

| Capa | Archivo |
|---|---|
| UI | `ui/dashboard/PerfilAlumnoScreen.kt` (`FotoAlumno`, `TarjetaContrasena`, `TarjetaNip`, `CampoSeguridad`) |
| Estado | `viewmodel/PerfilAlumnoViewModel.kt` (`cambiarFoto`, `quitarFoto`, `seleccionarSeccion`, `cambiarNip`, `cambiarPassword`, `cerrarSesion`) |
| Foto | `data/FotoPerfil.kt` (`FotoPerfilStore`, `FotoPerfilArchivos`) |
| Red | `service/SiiaAuthService.kt` (`cambiarNip`, `cambiarPassword`) |
| Pruebas | `PerfilAlumnoViewModelTest`, `FotoPerfilTest`, `SiiaHttpAuthServiceTest` |

## Historial

Hasta la app 2.5 el formulario de contraseña estaba apagado y llevaba al portal, porque la API no lo permitía (DEC-047). Se encendió con la API 2.4 (DEC-050).
