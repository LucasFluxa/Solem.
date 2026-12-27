package com.example.ui.horario

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.BloqueHorarioEntity
import com.example.ui.theme.SolemBackground
import com.example.ui.theme.SolemBorder
import com.example.ui.theme.SolemPrimaryBlue
import com.example.ui.theme.SolemPrimaryBlueLight
import com.example.ui.theme.SolemSurfaceCard
import com.example.ui.theme.SolemTextMuted
import com.example.ui.theme.SolemTextPrimary
import java.util.Calendar

private val NOMBRES_DIAS = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb")

@Composable
fun SalasLibresScreen(
    bloques: List<BloqueHorarioEntity>,
    sede: String,
    periodo: String,
    onClose: () -> Unit
) {
    val inicial = remember {
        val c = Calendar.getInstance()
        moduloPorDefecto((c.get(Calendar.DAY_OF_WEEK) + 5) % 7, c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE))
    }
    var dia by rememberSaveable { mutableStateOf(inicial.first) }
    var modulo by rememberSaveable { mutableStateOf(inicial.second) }
    var busqueda by rememberSaveable { mutableStateOf("") }

    val usos = remember(bloques) { bloques.map { UsoSala(it.sala, it.dia, it.bloque) } }
    val libres = remember(usos, dia, modulo) { salasLibres(usos, dia, modulo) }
    val visibles = remember(libres, busqueda) { libres.filter { it.sala.contains(busqueda.trim(), ignoreCase = true) } }

    BackHandler(onBack = onClose)

    Column(
        Modifier
            .fillMaxSize()
            .background(SolemBackground)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        TextButton(onClick = onClose) { Text("‹ Volver al horario", color = SolemPrimaryBlueLight) }
        Text("Salas libres", style = MaterialTheme.typography.displayMedium, color = SolemTextPrimary)
        Text(
            "$sede · $periodo · según el horario de clases",
            style = MaterialTheme.typography.bodySmall,
            color = SolemTextMuted
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
            items(NOMBRES_DIAS.size) { i -> Opcion(NOMBRES_DIAS[i], i == dia) { dia = i } }
        }
        LazyRow(
            state = rememberLazyListState(initialFirstVisibleItemIndex = (modulo - 1).coerceAtLeast(0)),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp)
        ) {
            items(MODULOS) { i -> Opcion(hora(inicioDeBloque(i * 2 + 1)), i == modulo) { modulo = i } }
        }
        OutlinedTextField(
            value = busqueda,
            onValueChange = { busqueda = it },
            placeholder = { Text("Buscar sala o edificio") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )
        Text(
            if (usos.isEmpty()) "No hay horario cargado para esta sede y periodo." else "${visibles.size} salas sin clases",
            style = MaterialTheme.typography.labelSmall,
            color = SolemTextMuted
        )

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            items(visibles, key = { it.sala }) { libre ->
                Row(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SolemSurfaceCard)
                        .border(1.dp, SolemBorder, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(libre.sala, style = MaterialTheme.typography.titleMedium, color = SolemTextPrimary, modifier = Modifier.weight(1f))
                    Text(
                        libre.hasta?.let { "Libre hasta ${hora(it)}" } ?: "Resto del día",
                        style = MaterialTheme.typography.bodySmall,
                        color = SolemPrimaryBlueLight
                    )
                }
            }
        }
    }
}

@Composable
private fun Opcion(texto: String, elegida: Boolean, onClick: () -> Unit) {
    Text(
        texto,
        style = MaterialTheme.typography.labelMedium,
        color = if (elegida) Color.White else SolemTextMuted,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (elegida) SolemPrimaryBlue else SolemSurfaceCard)
            .border(1.dp, SolemBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}
