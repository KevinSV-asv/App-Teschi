package com.example.appteschi.viewmodel

import com.example.appteschi.data.UserSession
import com.example.appteschi.service.CambioNip
import com.example.appteschi.testutil.FakeFotoPerfilStore
import com.example.appteschi.testutil.FakeSiiaAuthService
import com.example.appteschi.testutil.cuentaDePrueba
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PerfilAlumnoViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        UserSession.establecer(cuentaDePrueba(), "token-de-prueba", 480)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        UserSession.limpiar()
    }

    @Test
    fun `muestra los datos del SIIA de la sesion`() {
        val e = PerfilAlumnoViewModel(FakeSiiaAuthService()).uiState.value
        assertEquals("ALUMNO DE PRUEBA UNO", e.nombreCompleto)
        assertEquals("2099000001", e.matricula)
        assertEquals("INGENIERÍA EN SISTEMAS COMPUTACIONALES", e.carrera)
        assertEquals("a***o@teschi.edu.mx", e.correo)
    }

    @Test
    fun `cambiar NIP manda el usuario y la contrasena al SIIA`() = runTest {
        val siia = FakeSiiaAuthService()
        val vm = PerfilAlumnoViewModel(siia)
        vm.cambiarNip("secreto", "1234", "5678", "5678")
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, siia.llamadasCambiar)
        assertEquals(0, siia.llamadas)
        assertEquals("2099000001", siia.ultimoUsuarioCambiar)
        assertEquals("secreto", siia.ultimaPasswordCambiar)
        assertEquals("1234", siia.ultimoNipActualCambiar)
        assertEquals("5678", siia.ultimoNuevoNip)
        assertEquals("Tu NIP se actualizó.", vm.uiState.value.mensajeNip)
        assertFalse(vm.uiState.value.cambiandoNip)
    }

    @Test
    fun `el NIP actual es opcional`() = runTest {
        val siia = FakeSiiaAuthService()
        val vm = PerfilAlumnoViewModel(siia)
        vm.cambiarNip("secreto", "", "5678", "5678")
        dispatcher.scheduler.advanceUntilIdle()
        assertNull(siia.ultimoNipActualCambiar)
        assertEquals("Tu NIP se actualizó.", vm.uiState.value.mensajeNip)
    }

    @Test
    fun `la sesion pasa a usar el token renovado`() = runTest {
        val vm = PerfilAlumnoViewModel(FakeSiiaAuthService())
        vm.cambiarNip("secreto", "1234", "5678", "5678")
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("token-renovado", UserSession.token)
        assertEquals("2099000001", UserSession.matricula)
    }

    @Test
    fun `si el SIIA no manda token se conserva el de la sesion`() = runTest {
        val siia = FakeSiiaAuthService(resultadoCambiar = Result.success(CambioNip("Listo.", null, 480)))
        val vm = PerfilAlumnoViewModel(siia)
        vm.cambiarNip("secreto", "1234", "5678", "5678")
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("token-de-prueba", UserSession.token)
        assertEquals("Listo.", vm.uiState.value.mensajeNip)
    }

    @Test
    fun `si el SIIA rechaza el cambio se muestra su mensaje y no se toca la sesion`() = runTest {
        val siia = FakeSiiaAuthService(resultadoCambiar = Result.failure(IllegalStateException("Usuario o password incorrectos.")))
        val vm = PerfilAlumnoViewModel(siia)
        vm.cambiarNip("mala", "1234", "5678", "5678")
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("Usuario o password incorrectos.", vm.uiState.value.errorNip)
        assertNull(vm.uiState.value.mensajeNip)
        assertFalse(vm.uiState.value.cambiandoNip)
        assertEquals("token-de-prueba", UserSession.token)
    }

    @Test
    fun `valida los datos antes de llamar al SIIA`() = runTest {
        val siia = FakeSiiaAuthService()
        val vm = PerfilAlumnoViewModel(siia)

        vm.cambiarNip(" ", "1234", "5678", "5678")
        assertEquals("Escribe tu contraseña actual para autorizar el cambio.", vm.uiState.value.errorNip)
        vm.cambiarNip("secreto", "12", "5678", "5678")
        assertEquals("El NIP actual debe tener 4 dígitos.", vm.uiState.value.errorNip)
        vm.cambiarNip("secreto", "1234", "56", "56")
        assertEquals("El nuevo NIP debe tener 4 dígitos.", vm.uiState.value.errorNip)
        vm.cambiarNip("secreto", "1234", "5678", "8765")
        assertEquals("Los NIP nuevos no coinciden.", vm.uiState.value.errorNip)
        vm.cambiarNip("secreto", "1234", "1234", "1234")
        assertEquals("El nuevo NIP debe ser distinto del actual.", vm.uiState.value.errorNip)

        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, siia.llamadasCambiar)
    }

    @Test
    fun `cambiar contrasena manda usuario, actual y nueva al SIIA`() = runTest {
        val siia = FakeSiiaAuthService()
        val vm = PerfilAlumnoViewModel(siia)
        vm.cambiarPassword("actual-1", "nueva-123", "nueva-123")
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, siia.llamadasCambiarPassword)
        assertEquals("2099000001", siia.ultimoUsuarioPassword)
        assertEquals("actual-1", siia.ultimaPasswordActual)
        assertEquals("nueva-123", siia.ultimoNuevoPassword)
        assertEquals("Contraseña actualizada correctamente.", vm.uiState.value.mensajePassword)
        assertNull(vm.uiState.value.errorPassword)
        assertFalse(vm.uiState.value.cambiandoPassword)
        assertEquals("token-de-prueba", UserSession.token)
    }

    @Test
    fun `cambiar contrasena valida como el SIIA antes de llamarlo`() = runTest {
        val siia = FakeSiiaAuthService()
        val vm = PerfilAlumnoViewModel(siia)

        vm.cambiarPassword(" ", "nueva-123", "nueva-123")
        assertEquals("Escribe tu contraseña actual.", vm.uiState.value.errorPassword)
        vm.cambiarPassword("actual-1", "corta", "corta")
        assertEquals("La nueva contraseña debe tener al menos 6 caracteres.", vm.uiState.value.errorPassword)
        vm.cambiarPassword("actual-1", "actual-1", "actual-1")
        assertEquals("La nueva contraseña debe ser distinta de la actual.", vm.uiState.value.errorPassword)
        vm.cambiarPassword("actual-1", "nueva-123", "nueva-321")
        assertEquals("Las contraseñas nuevas no coinciden.", vm.uiState.value.errorPassword)

        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, siia.llamadasCambiarPassword)
    }

    @Test
    fun `si el SIIA rechaza la contrasena se muestra su mensaje`() = runTest {
        val siia = FakeSiiaAuthService(resultadoCambiarPassword = Result.failure(IllegalStateException("La contraseña actual es incorrecta.")))
        val vm = PerfilAlumnoViewModel(siia)
        vm.cambiarPassword("mala-123", "nueva-123", "nueva-123")
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("La contraseña actual es incorrecta.", vm.uiState.value.errorPassword)
        assertNull(vm.uiState.value.mensajePassword)
        assertFalse(vm.uiState.value.cambiandoPassword)
        vm.limpiarMensajePassword()
        assertNull(vm.uiState.value.errorPassword)
    }

    @Test
    fun `empieza mostrando todo y cambia de seccion`() {
        val vm = PerfilAlumnoViewModel(FakeSiiaAuthService())
        assertEquals(SeccionSeguridad.TODO, vm.uiState.value.seccion)
        vm.seleccionarSeccion(SeccionSeguridad.NIP)
        assertEquals(SeccionSeguridad.NIP, vm.uiState.value.seccion)
    }

    @Test
    fun `sin foto guardada muestra el icono`() {
        assertNull(PerfilAlumnoViewModel(FakeSiiaAuthService(), FakeFotoPerfilStore()).uiState.value.fotoRuta)
    }

    @Test
    fun `muestra la foto guardada de esta cuenta y no la de otra`() {
        val propia = FakeFotoPerfilStore(mutableMapOf("2099000001" to "/fotos/mia.jpg"))
        assertEquals("/fotos/mia.jpg", PerfilAlumnoViewModel(FakeSiiaAuthService(), propia).uiState.value.fotoRuta)

        val ajena = FakeFotoPerfilStore(mutableMapOf("2099000002" to "/fotos/otra.jpg"))
        assertNull(PerfilAlumnoViewModel(FakeSiiaAuthService(), ajena).uiState.value.fotoRuta)
    }

    @Test
    fun `cambiar la foto la guarda en la cuenta y avisa que hay una nueva`() = runTest {
        val fotos = FakeFotoPerfilStore()
        val vm = PerfilAlumnoViewModel(FakeSiiaAuthService(), fotos)
        vm.cambiarFoto { null }
        assertTrue(vm.uiState.value.guardandoFoto)
        dispatcher.scheduler.advanceUntilIdle()

        val e = vm.uiState.value
        assertEquals("/fotos/nueva.jpg", e.fotoRuta)
        assertEquals(1, e.fotoVersion)
        assertFalse(e.guardandoFoto)
        assertNull(e.errorFoto)
        assertEquals("/fotos/nueva.jpg", fotos.ruta("2099000001"))
    }

    @Test
    fun `no guarda dos fotos a la vez`() = runTest {
        val fotos = FakeFotoPerfilStore()
        val vm = PerfilAlumnoViewModel(FakeSiiaAuthService(), fotos)
        vm.cambiarFoto { null }
        vm.cambiarFoto { null }
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, fotos.guardadas)
    }

    @Test
    fun `una imagen que no sirve avisa y conserva la foto anterior`() = runTest {
        val fotos = FakeFotoPerfilStore(mutableMapOf("2099000001" to "/fotos/mia.jpg"), resultadoGuardar = null)
        val vm = PerfilAlumnoViewModel(FakeSiiaAuthService(), fotos)
        vm.cambiarFoto { null }
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(MENSAJE_FOTO_NO_VALIDA, vm.uiState.value.errorFoto)
        assertEquals("/fotos/mia.jpg", vm.uiState.value.fotoRuta)
        assertFalse(vm.uiState.value.guardandoFoto)

        vm.errorFotoMostrado()
        assertNull(vm.uiState.value.errorFoto)
    }

    @Test
    fun `quitar la foto la borra`() = runTest {
        val fotos = FakeFotoPerfilStore(mutableMapOf("2099000001" to "/fotos/mia.jpg"))
        val vm = PerfilAlumnoViewModel(FakeSiiaAuthService(), fotos)
        vm.quitarFoto()
        dispatcher.scheduler.advanceUntilIdle()
        assertNull(vm.uiState.value.fotoRuta)
        assertNull(fotos.ruta("2099000001"))
    }

    @Test
    fun `cerrar sesion no borra la foto de la cuenta`() {
        val fotos = FakeFotoPerfilStore(mutableMapOf("2099000001" to "/fotos/mia.jpg"))
        PerfilAlumnoViewModel(FakeSiiaAuthService(), fotos).cerrarSesion()
        assertEquals("/fotos/mia.jpg", fotos.ruta("2099000001"))
    }

    @Test
    fun `cerrar sesion borra el token`() {
        PerfilAlumnoViewModel(FakeSiiaAuthService()).cerrarSesion()
        assertNull(UserSession.token)
    }
}
