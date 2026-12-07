package com.example.appteschi.service

import com.example.appteschi.core.config.SiiaEndpoints
import com.example.appteschi.testutil.cuentaDePrueba
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Llama de verdad por HTTP, pero a un SIIA falso (MockWebServer): comprueba lo
 * que la app manda y cómo entiende lo que el SIIA responde. Datos ficticios.
 */
class SiiaHttpAuthServiceTest {

    private lateinit var siia: MockWebServer
    private lateinit var servicio: SiiaHttpAuthService

    private val usuarioJson = """
        { "usuario": "2099000001", "numUsuario": "2099000001", "nombre": "ALUMNO", "paterno": "DE PRUEBA", "materno": "UNO",
          "nombreCompleto": "ALUMNO DE PRUEBA UNO", "correo": "a***o@teschi.edu.mx", "tipo": "E", "idArea": 4,
          "area": "INGENIERÍA EN SISTEMAS COMPUTACIONALES", "idCarrera": 4, "tipoCarrera": "L", "permisos": "",
          "cambioPw": 0, "puedeAsistencia": false }
    """.trimIndent()

    @Before
    fun setUp() {
        siia = MockWebServer().apply { start() }
        servicio = SiiaHttpAuthService(SiiaEndpoints(siia.url("/Teschi/api").toString()), ClienteHttp.nuevo())
    }

    @After
    fun tearDown() = siia.shutdown()

    private fun responde(codigo: Int, cuerpo: String) =
        siia.enqueue(MockResponse().setResponseCode(codigo).setBody(cuerpo).setHeader("Content-Type", "application/json"))

    @Test
    fun `login manda usuario y contrasena a login_ashx y pasa al NIP con el tempToken`() = runTest {
        responde(200, """{ "ok": true, "mensaje": "", "requiereNip": true, "tieneNip": true, "tempToken": "temp-1",
                          "token": null, "expiraEnMinutos": 0, "usuario": $usuarioJson }""")

        val r = servicio.login(" 2099000001 ", "secreta")

        val peticion = siia.takeRequest()
        assertEquals("POST", peticion.method)
        assertEquals("/Teschi/api/login.ashx", peticion.path)
        val cuerpo = JSONObject(peticion.body.readUtf8())
        assertEquals("2099000001", cuerpo.getString("usuario"))
        assertEquals("secreta", cuerpo.getString("password"))
        assertTrue(peticion.getHeader("User-Agent")!!.startsWith("AppTESCHI-Android/"))

        r as SiiaLoginResultado.RequiereNip
        assertEquals("temp-1", r.tempToken)
        assertTrue(r.tieneNip)
        assertEquals("ALUMNO DE PRUEBA UNO", r.cuenta!!.nombreCompleto)
        assertEquals("INGENIERÍA EN SISTEMAS COMPUTACIONALES", r.cuenta!!.carrera)
        assertEquals(4, r.cuenta!!.idCarrera)
        assertTrue(r.cuenta!!.esAlumno)
    }

    @Test
    fun `login sin bloque usuario sigue al NIP sin cuenta`() = runTest {
        responde(200, """{ "ok": true, "requiereNip": true, "tieneNip": false, "tempToken": "temp-2", "usuario": null }""")
        val r = servicio.login("2099000001", "secreta") as SiiaLoginResultado.RequiereNip
        assertEquals(false, r.tieneNip)
        assertNull(r.cuenta)
    }

    @Test
    fun `login con contrasena incorrecta muestra el mensaje del SIIA`() = runTest {
        responde(401, """{ "ok": false, "mensaje": "Usuario o password incorrectos.", "usuario": null }""")
        val r = servicio.login("2099000001", "mala") as SiiaLoginResultado.Error
        assertEquals("Usuario o password incorrectos.", r.mensaje)
    }

    @Test
    fun `login con respuesta HTML del servidor no truena`() = runTest {
        siia.enqueue(MockResponse().setResponseCode(500).setBody("<html>Runtime Error</html>"))
        val r = servicio.login("2099000001", "secreta") as SiiaLoginResultado.Error
        assertEquals("El SIIA no respondió correctamente. Intenta más tarde.", r.mensaje)
    }

    @Test
    fun `verificar NIP manda accion verificar y entrega el token final con usuarioInfo`() = runTest {
        responde(200, """{ "ok": true, "token": "token-final", "expiraEnMinutos": 480, "usuarioInfo": $usuarioJson }""")

        val r = servicio.verificarNip("temp-1", "1234", cuentaPaso1 = null)

        val peticion = siia.takeRequest()
        assertEquals("/Teschi/api/nip.ashx", peticion.path)
        val cuerpo = JSONObject(peticion.body.readUtf8())
        assertEquals("verificar", cuerpo.getString("accion"))
        assertEquals("temp-1", cuerpo.getString("tempToken"))
        assertEquals("1234", cuerpo.getString("nip"))

        val sesion = (r as SiiaNipResultado.Sesion).sesion
        assertEquals("token-final", sesion.token)
        assertEquals(480, sesion.expiraEnMinutos)
        assertEquals("2099000001", sesion.cuenta.matricula)
    }

    @Test
    fun `si el NIP no repite los datos se usan los del paso 1`() = runTest {
        responde(200, """{ "ok": true, "token": "token-final", "expiraEnMinutos": 480 }""")
        val r = servicio.verificarNip("temp-1", "1234", cuentaPaso1 = cuentaDePrueba()) as SiiaNipResultado.Sesion
        assertEquals(cuentaDePrueba(), r.sesion.cuenta)
    }

    @Test
    fun `sin datos de la cuenta en ningun paso no entra`() = runTest {
        responde(200, """{ "ok": true, "token": "token-final", "expiraEnMinutos": 480 }""")
        val r = servicio.verificarNip("temp-1", "1234", cuentaPaso1 = null) as SiiaNipResultado.Error
        assertEquals("El SIIA no devolvió los datos de tu cuenta. Intenta más tarde.", r.mensaje)
    }

    @Test
    fun `NIP incorrecto muestra el mensaje del SIIA o uno por defecto`() = runTest {
        responde(401, """{ "ok": false, "mensaje": "NIP incorrecto. Te quedan 2 intentos." }""")
        assertEquals("NIP incorrecto. Te quedan 2 intentos.", (servicio.verificarNip("t", "0000", null) as SiiaNipResultado.Error).mensaje)

        responde(401, """{ "ok": false }""")
        assertEquals("NIP incorrecto.", (servicio.verificarNip("t", "0000", null) as SiiaNipResultado.Error).mensaje)
    }

    @Test
    fun `crear NIP manda accion configurar con la confirmacion`() = runTest {
        responde(200, """{ "ok": true, "token": "token-final", "expiraEnMinutos": 480, "usuarioInfo": $usuarioJson }""")
        servicio.crearNip("temp-2", "4321", "4321", cuentaPaso1 = null)
        val cuerpo = JSONObject(siia.takeRequest().body.readUtf8())
        assertEquals("configurar", cuerpo.getString("accion"))
        assertEquals("4321", cuerpo.getString("nuevoNip"))
        assertEquals("4321", cuerpo.getString("confirmarNip"))
    }

    @Test
    fun `cambiar contrasena usa su endpoint con usuario y contrasena actual, sin Bearer`() = runTest {
        responde(200, """{ "ok": true, "mensaje": "Contraseña actualizada correctamente.", "usuario": "2099000001", "tipoUsuario": "E", "codigo": "DAE" }""")
        val r = servicio.cambiarPassword("2099000001", "actual-1", "nueva-123", "nueva-123").getOrThrow()
        assertEquals("Contraseña actualizada correctamente.", r)
        val peticion = siia.takeRequest()
        assertEquals("POST", peticion.method)
        assertEquals("/Teschi/api/cambiar-password.ashx", peticion.path)
        assertNull(peticion.getHeader("Authorization"))
        val cuerpo = JSONObject(peticion.body.readUtf8())
        assertEquals("2099000001", cuerpo.getString("usuario"))
        assertEquals("actual-1", cuerpo.getString("passwordActual"))
        assertEquals("nueva-123", cuerpo.getString("nuevoPassword"))
        assertEquals("nueva-123", cuerpo.getString("confirmarPassword"))
        assertEquals(false, cuerpo.has("nuevoUsuario"))
    }

    @Test
    fun `cambiar contrasena explica cada rechazo del SIIA`() = runTest {
        responde(401, """{ "ok": false, "mensaje": "La contraseña actual es incorrecta." }""")
        assertEquals(
            "La contraseña actual es incorrecta.",
            servicio.cambiarPassword("2099000001", "mala", "nueva-123", "nueva-123").exceptionOrNull()!!.message
        )
        responde(401, "<html>Error</html>")
        assertEquals(
            "La contraseña actual no es correcta.",
            servicio.cambiarPassword("2099000001", "mala", "nueva-123", "nueva-123").exceptionOrNull()!!.message
        )
        responde(422, "")
        assertTrue(servicio.cambiarPassword("2099000001", "actual-1", "corta", "corta").exceptionOrNull()!!.message!!.contains("al menos 6"))
        responde(429, "")
        assertEquals(
            "Demasiados intentos. Espera un momento e inténtalo de nuevo.",
            servicio.cambiarPassword("2099000001", "actual-1", "nueva-123", "nueva-123").exceptionOrNull()!!.message
        )
        responde(200, """{ "ok": false, "mensaje": "La confirmación no coincide." }""")
        assertEquals(
            "La confirmación no coincide.",
            servicio.cambiarPassword("2099000001", "actual-1", "nueva-123", "nueva-123").exceptionOrNull()!!.message
        )
    }

    @Test
    fun `recuperar contrasena manda la CURP y dice a que correo llego el enlace`() = runTest {
        responde(200, """{ "ok": true, "mensaje": "Se ha enviado el enlace.", "correoEnmascarado": "a***o@teschi.edu.mx", "expiraEnMinutos": 20 }""")
        assertEquals(
            "Te enviamos un enlace a a***o@teschi.edu.mx para crear una nueva contraseña. Vence en 20 minutos.",
            servicio.recuperarPassword(" xxxx010101hdfxxx09 ").getOrThrow()
        )
        val peticion = siia.takeRequest()
        assertEquals("/Teschi/api/recuperar-password.ashx", peticion.path)
        assertNull(peticion.getHeader("Authorization"))
        assertEquals("XXXX010101HDFXXX09", JSONObject(peticion.body.readUtf8()).getString("curp"))

        responde(200, """{ "ok": true, "mensaje": "Se ha enviado el enlace." }""")
        assertEquals("Se ha enviado el enlace.", servicio.recuperarPassword("XXXX010101HDFXXX09").getOrThrow())
    }

    @Test
    fun `recuperar contrasena explica cada rechazo del SIIA`() = runTest {
        responde(404, "")
        assertEquals(
            "No hay una cuenta con correo activo para esa CURP. Acude a Servicios Escolares.",
            servicio.recuperarPassword("XXXX010101HDFXXX09").exceptionOrNull()!!.message
        )
        responde(429, """{ "ok": false, "mensaje": "Límite de solicitudes excedido." }""")
        assertEquals("Límite de solicitudes excedido.", servicio.recuperarPassword("XXXX010101HDFXXX09").exceptionOrNull()!!.message)
    }

    @Test
    fun `cambiar NIP autoriza con usuario y contrasena en su endpoint, sin Bearer`() = runTest {
        responde(200, """{ "ok": true, "mensaje": "NIP actualizado correctamente.", "token": "token-renovado", "expiraEnMinutos": 480 }""")
        val r = servicio.cambiarNip("2099000001", "secreto", "1234", "5678", "5678").getOrThrow()
        assertEquals("NIP actualizado correctamente.", r.mensaje)
        assertEquals("token-renovado", r.token)
        assertEquals(480, r.expiraEnMinutos)
        val peticion = siia.takeRequest()
        assertEquals("POST", peticion.method)
        assertEquals("/Teschi/api/cambio-nip.ashx", peticion.path)
        assertEquals(null, peticion.getHeader("Authorization"))
        val cuerpo = JSONObject(peticion.body.readUtf8())
        assertEquals("2099000001", cuerpo.getString("usuario"))
        assertEquals("secreto", cuerpo.getString("password"))
        assertEquals("1234", cuerpo.getString("nipActual"))
        assertEquals("5678", cuerpo.getString("nuevoNip"))
        assertEquals("5678", cuerpo.getString("confirmarNip"))
        assertEquals(false, cuerpo.has("accion"))
    }

    @Test
    fun `sin NIP actual no manda ese campo`() = runTest {
        responde(200, """{ "ok": true, "token": "token-renovado" }""")
        servicio.cambiarNip("2099000001", "secreto", null, "5678", "5678").getOrThrow()
        assertEquals(false, JSONObject(siia.takeRequest().body.readUtf8()).has("nipActual"))
    }

    @Test
    fun `una respuesta sin ok ni token tambien es exito`() = runTest {
        responde(200, """{ "mensaje": "Listo." }""")
        val r = servicio.cambiarNip("2099000001", "secreto", null, "5678", "5678").getOrThrow()
        assertEquals("Listo.", r.mensaje)
        assertEquals(null, r.token)
    }

    @Test
    fun `una contrasena o NIP incorrectos fallan con el mensaje del SIIA`() = runTest {
        responde(401, """{ "ok": false, "mensaje": "Usuario o password incorrectos." }""")
        val r = servicio.cambiarNip("2099000001", "mala", null, "5678", "5678")
        assertEquals("Usuario o password incorrectos.", r.exceptionOrNull()!!.message)
    }

    @Test
    fun `si el SIIA no explica el rechazo se da un mensaje claro`() = runTest {
        responde(401, "<html>Error</html>")
        assertEquals(
            "La contraseña o el NIP actual no son correctos.",
            servicio.cambiarNip("2099000001", "mala", null, "5678", "5678").exceptionOrNull()!!.message
        )
        responde(429, "")
        assertEquals(
            "Demasiados intentos. Espera un momento e inténtalo de nuevo.",
            servicio.cambiarNip("2099000001", "mala", null, "5678", "5678").exceptionOrNull()!!.message
        )
        responde(500, "<html>Error</html>")
        assertEquals(
            "No se pudo cambiar tu NIP.",
            servicio.cambiarNip("2099000001", "secreto", null, "5678", "5678").exceptionOrNull()!!.message
        )
    }

    @Test
    fun `ok falso con 200 no cuenta como cambio`() = runTest {
        responde(200, """{ "ok": false, "mensaje": "Los NIP no coinciden." }""")
        assertEquals(
            "Los NIP no coinciden.",
            servicio.cambiarNip("2099000001", "secreto", null, "5678", "5678").exceptionOrNull()!!.message
        )
    }
}
