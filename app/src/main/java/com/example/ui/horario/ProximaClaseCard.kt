package com.example.ui.horario

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SolemAccentCyan
import com.example.ui.theme.SolemBorder
import com.example.ui.theme.SolemSurfaceCard
import com.example.ui.theme.SolemSurfaceVariant
import com.example.ui.theme.SolemTextMuted
import com.example.ui.theme.SolemTextPrimary
import com.example.ui.theme.SolemTextSecondary
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.delay
import java.util.Calendar

private val DIAS = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")

/** Día (0 = lunes) y minutos desde las 00:00. */
private fun momentoActual(): Pair<Int, Int> {
    val c = Calendar.getInstance()
    return (c.get(Calendar.DAY_OF_WEEK) + 5) % 7 to c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
}

/** La próxima clase y los minutos actuales, refrescados solos. */
@Composable
fun rememberProximaClase(bloques: List<EnrolledClassBlock>): Pair<Proxima?, Int> {
    val momento by produceState(initialValue = momentoActual()) {
        while (true) {
            value = momentoActual()
            delay(15_000)
        }
    }
    val proxima = remember(bloques, momento) { proximaClase(bloques, momento.first, momento.second) }
    return proxima to momento.second
}

@Composable
fun ProximaClaseCard(
    proxima: Proxima,
    ahora: Int,
    bloques: List<EnrolledClassBlock>,
    onClick: (EnrolledClassBlock) -> Unit
) {
    val c = proxima.clase
    var plegada by rememberSaveable { mutableStateOf(false) }
    // Si hoy no quedan clases no hay cuenta regresiva: basta una línea
    val compacta = plegada || proxima.enDias > 0
    val minutos = if (proxima.enCurso) c.fin - ahora else c.inicio - ahora
    val sala = c.clase.sala ?: "Sala por definir"
    val cuando = when {
        proxima.enCurso -> "En clase, quedan $minutos min"
        proxima.enDias == 0 -> "Próxima clase en ${if (minutos < 60) "$minutos min" else "${minutos / 60} h ${minutos % 60} min"}"
        proxima.enDias == 1 -> "Mañana a las ${hora(c.inicio)}"
        else -> "El ${DIAS[c.clase.dia]} a las ${hora(c.inicio)}"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SolemSurfaceCard)
            .border(1.dp, SolemBorder, RoundedCornerShape(18.dp))
            .clickable { onClick(c.clase) }
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .padding(start = 14.dp, end = 4.dp, bottom = 10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = cuando,
                style = MaterialTheme.typography.bodyMedium,
                color = SolemTextSecondary,
                modifier = Modifier.weight(1f)
            )
            if (proxima.enDias == 0) {
                IconButton(onClick = { plegada = !plegada }) {
                    Icon(
                        imageVector = if (plegada) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                        contentDescription = if (plegada) "Agrandar" else "Achicar",
                        tint = SolemTextMuted
                    )
                }
            } else {
                Spacer(Modifier.height(36.dp))
            }
        }

        Column(Modifier.padding(end = 10.dp)) {
            if (!compacta) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        val grande = if (minutos < 60) "$minutos" else "${minutos / 60}:${"%02d".format(minutos % 60)}"
                        // El número sube al cambiar, como un contador
                        AnimatedContent(
                            targetState = grande,
                            transitionSpec = {
                                (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
                            },
                            label = "Cuenta"
                        ) { valor ->
                            Text(valor, fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold, fontSize = 56.sp, lineHeight = 60.sp, color = SolemAccentCyan)
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (minutos < 60) "min" else "h", fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = SolemAccentCyan, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    Text(sala, fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = SolemTextPrimary, modifier = Modifier.padding(bottom = 8.dp))
                }
                if (proxima.enCurso) {
                    LinearProgressIndicator(
                        progress = { ((ahora - c.inicio).toFloat() / (c.fin - c.inicio)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        color = SolemAccentCyan,
                        trackColor = SolemSurfaceVariant
                    )
                }
            }
            Text(
                text = if (compacta) "${c.clase.asignaturaNombre} · $sala"
                else "${c.clase.asignaturaNombre} · ${if (proxima.enCurso) "hasta ${hora(c.fin)}" else hora(c.inicio)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = SolemTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!compacta) {
                clasesDelDia(bloques, c.clase.dia).firstOrNull { it.inicio >= c.fin }?.let {
                    Text(
                        text = "Después: ${it.clase.asignaturaNombre}, ${hora(it.inicio)} en ${it.clase.sala ?: "sala por definir"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SolemTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
