package com.example.ui.configuracion

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.UsmDataRepository
import com.example.data.siga.RamoSiga
import com.example.data.siga.leerAvance
import com.example.data.siga.promedioPonderado
import com.example.ui.theme.SolemBackground
import com.example.ui.theme.SolemTextPrimary
import com.example.ui.theme.SolemTextSecondary
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray

private const val SIGA = "https://siga.usm.cl/pag/home.jsp"

// SIGA usa marcos: se busca el que tiene el avance y se devuelven sus filas
private const val LEER_FILAS = """
(function buscar(w) {
  try {
    if (w.location.hostname === 'siga.usm.cl' && w.location.pathname.endsWith('/insc_avancecurricular.jsp'))
      return Array.from(w.document.querySelectorAll('tr'))
        .filter(function (r) { return !r.querySelector('table'); })
        .map(function (r) { return Array.from(r.cells).map(function (c) { return c.textContent.replace(/\s+/g, ' ').trim(); }); });
    for (var i = 0; i < w.frames.length; i++) { var f = buscar(w.frames[i]); if (f) return f; }
  } catch (e) {}
  return null;
})(window)
"""

/** El usuario inicia sesión en la página de SIGA; la app nunca ve ni guarda su contraseña. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ImportarSiga(
    repository: UsmDataRepository,
    userPreferencesRepository: UserPreferencesRepository,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mensaje by remember { mutableStateOf<String?>(null) }
    var terminado by remember { mutableStateOf(false) }

    val web = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            // SIGA está pensado para pantallas de escritorio
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val url = request.url
                    val esUsm = url.scheme == "https" && (url.host == "usm.cl" || url.host?.endsWith(".usm.cl") == true)
                    return !esUsm // no salir de la universidad
                }
            }
            loadUrl(SIGA)
        }
    }

    // Al salir se borra la sesión
    DisposableEffect(Unit) {
        onDispose {
            CookieManager.getInstance().removeAllCookies(null)
            WebStorage.getInstance().deleteAllData()
            web.clearCache(true)
            web.destroy()
        }
    }

    BackHandler { if (web.canGoBack()) web.goBack() else onClose() }

    Column(
        Modifier
            .fillMaxSize()
            .background(SolemBackground)
            .statusBarsPadding()
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("Importar desde SIGA", style = MaterialTheme.typography.titleLarge, color = SolemTextPrimary)
            Text(
                "Inicia sesión, abre \"Avance curricular\" y toca Importar. Tu contraseña no se guarda.",
                style = MaterialTheme.typography.bodySmall,
                color = SolemTextSecondary
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onClose) { Text("Cancelar") }
                Button(
                    onClick = {
                        web.evaluateJavascript(LEER_FILAS) { json ->
                            val ramos = leerAvance(filasDesdeJson(json))
                            if (ramos.isEmpty()) {
                                mensaje = "No encontré tu avance. Abre \"Avance curricular\" en SIGA y vuelve a tocar Importar."
                            } else {
                                scope.launch {
                                    mensaje = aplicar(ramos, repository, userPreferencesRepository)
                                    terminado = true
                                }
                            }
                        }
                    },
                    modifier = Modifier.padding(start = 8.dp)
                ) { Text("Importar") }
            }
        }
        AndroidView(factory = { web }, modifier = Modifier.fillMaxSize())
    }

    mensaje?.let {
        AlertDialog(
            onDismissRequest = { mensaje = null; if (terminado) onClose() },
            title = { Text(if (terminado) "Importación lista" else "Falta un paso") },
            text = { Text(it) },
            confirmButton = {
                TextButton(onClick = { mensaje = null; if (terminado) onClose() }) { Text("Entendido") }
            }
        )
    }
}

private fun filasDesdeJson(json: String?): List<List<String>> = runCatching {
    val filas = JSONArray(json)
    (0 until filas.length()).map { i ->
        val celdas = filas.getJSONArray(i)
        (0 until celdas.length()).map { celdas.getString(it) }
    }
}.getOrDefault(emptyList())

/** Marca los aprobados en la malla e inscribe los ramos en curso. Devuelve el resumen. */
private suspend fun aplicar(
    ramos: List<RamoSiga>,
    repository: UsmDataRepository,
    preferencias: UserPreferencesRepository
): String {
    val aprobados = ramos.filter { it.aprobado }.map { it.sigla }.distinct()
    aprobados.forEach { preferencias.setRamoAprobado(it, true) }

    val campus = preferencias.userPreferencesFlow.value.selectedCampus
    var inscritos = 0
    val periodos = mutableSetOf<String>()
    val sinHorario = mutableListOf<String>()
    ramos.filter { it.enCurso }.sortedBy { it.periodo }.forEach { ramo ->
        val numero = ramo.paralelo.toIntOrNull()
        val opciones = repository.getParalelosBySiglaAndPeriodo(ramo.sigla, ramo.periodo).first()
            .filter { it.paralelo.replace("P", "").trim().toIntOrNull() == numero }
        val elegido = opciones.firstOrNull { it.campus == campus } ?: opciones.firstOrNull()
        if (elegido == null) {
            sinHorario.add(ramo.sigla)
        } else {
            preferencias.enrollParalelo(ramo.sigla, elegido.paralelo, elegido.campus, ramo.periodo)
            inscritos++
            periodos.add(ramo.periodo)
        }
    }

    return buildString {
        append("Ramos aprobados marcados en tu malla: ${aprobados.size}.\n")
        append("Ramos en curso añadidos a tu horario: $inscritos.")
        if (periodos.isNotEmpty()) append(" (periodo ${periodos.sorted().joinToString()}; elígelo arriba en Configuración para verlos)")
        if (sinHorario.isNotEmpty()) append("\nSin horario publicado: ${sinHorario.joinToString(", ")}.")
        promedioPonderado(ramos)?.let {
            append("\n\nPromedio ponderado por créditos: ${"%.1f".format(it)} (no se guarda).")
        }
    }
}
