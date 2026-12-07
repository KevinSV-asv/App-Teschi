# Bitácora de Avances — 03 de Diciembre de 2026

- **Relacionado con:** [[MAPA_PROYECTO]], [[DECISIONES_TECNICAS]] (DEC-050), [[CAMBIOS_DE_CODIGO]] (v0.41), [[API_SIIA_Oficial]], [[07_PerfilAlumno]], [[2FA_Login]]

---

## Completado

- [x] **Revisión del proyecto y la bóveda** al retomar el trabajo. Hay dos copias: `AppTeschi` (la de trabajo, app 2.5 sin commit) y `AppTeschi_limpio` (2.4, la que coincide con GitHub). El historial limpio **ya está en GitHub**: ese pendiente del 05/11 quedó resuelto.
- [x] **APIs del SIIA en vivo** (sin credenciales, desde la PC del alumno): los 7 endpoints que usa la app responden como dice la especificación (401 sin token, 400/401 con datos ficticios).
- [x] **App 2.5 instalada** en el teléfono del alumno desde Android Studio.
- [x] **Especificación OpenAPI 2.4.0** del SIIA analizada: no reemplaza nada, agrega endpoints de contraseña. `nip.ashx` con `recuperar` está deshabilitado (403).
- [x] **App 2.6** (DEC-050):
  - Mi perfil cambia la contraseña con `cambiar-password.ashx`.
  - "¿Olvidaste tu contraseña?" en el login, con CURP → `recuperar-password.ashx`.
  - "¿Olvidaste tu NIP?" reemplaza el NIP con la contraseña, en lugar de la CURP.
- [x] Pruebas: **175/175** y APK 2.6 generado, en Android Studio con la configuración nueva "Pruebas y APK".
- [x] Bóveda: DEC-050, v0.41, [[API_SIIA_Oficial]], [[07_PerfilAlumno]], [[2FA_Login]], [[REGLAS_PROYECTO]], [[MAPA_PROYECTO]] y el README.

## Sin cambios, a propósito

- `login-nip.ashx`, `formato=EXCEL`, versiones POST de las consultas y token por `?token=`: la app no los necesita.
- La especificación 2.4.0 no se agregó al repositorio: solo la ve el Administrador del SIIA y describe endpoints internos.

---

## Pendiente

- [ ] **Unificar las copias:** pasar las apps 2.5 y 2.6 de `AppTeschi` a `AppTeschi_limpio` (o reclonar) y hacer commit desde la copia limpia. No hacer push desde `AppTeschi`: tiene el historial viejo con datos reales.
- [ ] Instalar la 2.6 en el teléfono y probar con una cuenta real: finales, Kardex, PDF, cambio de NIP, cambio de contraseña, "¿Olvidaste tu NIP?" y el correo de "¿Olvidaste tu contraseña?". Comprobar si cambiar la contraseña invalida la sesión.
- [ ] Confirmar con el alumno si conserva "¿Olvidaste tu NIP?" con contraseña (revierte lo que descartó DEC-049).
- [ ] Pedir a la escuela endpoints de reinscripción, intersemestral y foto; avisarles que con la contraseña se cambia el NIP.
- [ ] Apagar el servidor de casa si ya no se usa.
- [ ] Actualizar la documentación formal, `Documentacion_Word/` y el informe de residencia a la arquitectura actual.
