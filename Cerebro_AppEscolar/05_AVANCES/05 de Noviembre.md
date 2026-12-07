# Bitácora de Avances — 05 de Noviembre de 2026

- **Relacionado con:** [[MAPA_PROYECTO]], [[DECISIONES_TECNICAS]] (DEC-049), [[CAMBIOS_DE_CODIGO]] (v0.40), [[API_SIIA_Oficial]], [[01_POSTMAN_API]], [[07_PerfilAlumno]]

---

## Completado

- [x] **Nueva revisión de Swagger:** solo se agregó `POST /cambio-nip.ashx` y su alias. Sigue sin haber endpoints de cambio de contraseña, reinscripción, intersemestral ni foto.
- [x] **Postman:** petición 8 (comprueba sin cambiar nada) y 9 (cambia el NIP; se salta sin confirmación). Newman contra un SIIA falso: 30/30 y 34/34.
- [x] **App 2.5:** Mi perfil cambia el NIP con el endpoint nuevo, autorizando con la contraseña; el NIP actual es opcional y la sesión adopta el token renovado. **162/162** pruebas y recorrido en emulador.
- [x] Bóveda: DEC-049, v0.40, [[API_SIIA_Oficial]], [[01_POSTMAN_API]], [[07_PerfilAlumno]], [[REGLAS_PROYECTO]], [[MAPA_PROYECTO]].

---

## Pendiente

- [ ] **Subir el historial limpio a GitHub.** Sigue pendiente de lo decidido el 02/11/2026: el historial público aún contiene datos reales del alumno. El clasificador de permisos bloqueó la subida forzada, así que la ejecuta el dueño desde `AppTeschi_limpio`.
- [ ] Después de eso, hacer commit de los cambios de esta sesión (app 2.5), que aún no están en el repositorio.
- [ ] Probar con una cuenta real: colección de Postman y APK 2.5 (finales, Kardex, PDF y cambio de NIP).
- [ ] Avisar a la escuela: con solo la contraseña se puede cambiar el NIP (DEC-049), y faltan endpoints de **cambiar la contraseña**, reinscripción e intersemestrales.
- [ ] Actualizar la documentación formal y `Documentacion_Word/` a la arquitectura nueva antes de entregarla.
