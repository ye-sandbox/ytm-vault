package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.DecadeStat
import dev.yesandbox.ytmvault.domain.GenreStat
import dev.yesandbox.ytmvault.domain.ListeningFingerprint
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.archetypeLabel
import dev.yesandbox.ytmvault.ui.components.decade
import dev.yesandbox.ytmvault.ui.components.plays
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.cd_fingerprint_chart
import ytm_vault.composeapp.generated.resources.insights_axis_concentration
import ytm_vault.composeapp.generated.resources.insights_axis_consistency
import ytm_vault.composeapp.generated.resources.insights_axis_discovery
import ytm_vault.composeapp.generated.resources.insights_axis_replay
import ytm_vault.composeapp.generated.resources.insights_axis_variety
import ytm_vault.composeapp.generated.resources.insights_decades_genres
import ytm_vault.composeapp.generated.resources.insights_decades_heading
import ytm_vault.composeapp.generated.resources.insights_fingerprint
import ytm_vault.composeapp.generated.resources.insights_genres_heading
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ListeningFingerprintCard(
    fingerprint: ListeningFingerprint,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val webColor = MaterialTheme.colorScheme.outlineVariant
    val axes =
        listOf(
            stringResource(Res.string.insights_axis_consistency) to fingerprint.consistency.coerceIn(0f, 1f),
            stringResource(Res.string.insights_axis_discovery) to fingerprint.discovery.coerceIn(0f, 1f),
            stringResource(Res.string.insights_axis_variety) to fingerprint.variety.coerceIn(0f, 1f),
            stringResource(Res.string.insights_axis_concentration) to fingerprint.concentration.coerceIn(0f, 1f),
            stringResource(Res.string.insights_axis_replay) to fingerprint.replay.coerceIn(0f, 1f),
        )
    val radarCd =
        stringResource(
            Res.string.cd_fingerprint_chart,
            fingerprint.archetypeLabel,
            (axes[0].second * 100f).roundToInt(),
            (axes[1].second * 100f).roundToInt(),
            (axes[2].second * 100f).roundToInt(),
            (axes[3].second * 100f).roundToInt(),
            (axes[4].second * 100f).roundToInt(),
        )

    VaultCard(modifier = modifier.fillMaxWidth().testTag("insights_fingerprint_card")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(Res.string.insights_fingerprint), style = MaterialTheme.typography.titleMedium)
            VaultStatusBadge(label = fingerprint.archetypeLabel, tone = VaultBadgeTone.VAULTED)
        }
        Spacer(Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(124.dp).semantics { contentDescription = radarCd },
            ) {
                Canvas(modifier = Modifier.size(124.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = size.minDimension * 0.44f
                    listOf(0.33f, 0.66f, 1f).forEach { frac ->
                        val ringPath = Path()
                        for (i in 0 until 5) {
                            val angle = (-90.0 + i * 72.0) * PI / 180.0
                            val px = cx + (maxR * frac * cos(angle)).toFloat()
                            val py = cy + (maxR * frac * sin(angle)).toFloat()
                            if (i == 0) ringPath.moveTo(px, py) else ringPath.lineTo(px, py)
                        }
                        ringPath.close()
                        drawPath(ringPath, color = webColor, style = Stroke(width = 1.2f))
                    }
                    val dataPath = Path()
                    axes.forEachIndexed { i, (_, score) ->
                        val angle = (-90.0 + i * 72.0) * PI / 180.0
                        val ax = cx + (maxR * cos(angle)).toFloat()
                        val ay = cy + (maxR * sin(angle)).toFloat()
                        drawLine(webColor.copy(alpha = 0.7f), Offset(cx, cy), Offset(ax, ay), 1f)
                        val vx = cx + (maxR * score.coerceAtLeast(0.08f) * cos(angle)).toFloat()
                        val vy = cy + (maxR * score.coerceAtLeast(0.08f) * sin(angle)).toFloat()
                        if (i == 0) dataPath.moveTo(vx, vy) else dataPath.lineTo(vx, vy)
                    }
                    dataPath.close()
                    drawPath(dataPath, color = primary.copy(alpha = 0.24f))
                    drawPath(dataPath, color = primary, style = Stroke(width = 2.6f))
                    axes.forEachIndexed { i, (_, score) ->
                        val angle = (-90.0 + i * 72.0) * PI / 180.0
                        val vx = cx + (maxR * score.coerceAtLeast(0.08f) * cos(angle)).toFloat()
                        val vy = cy + (maxR * score.coerceAtLeast(0.08f) * sin(angle)).toFloat()
                        drawCircle(primary, radius = 3.8f, center = Offset(vx, vy))
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                axes.forEach { (label, score) -> AxisBarRow(label = label, score = score) }
            }
        }
    }
}

@Composable
private fun AxisBarRow(
    label: String,
    score: Float,
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = "${(score * 100f).roundToInt()}%",
                style = vaultMetricNumberStyle(sizeSp = 11f, weight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(VaultRadii.Hairline))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(score.coerceIn(0f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(VaultRadii.Hairline))
                        .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

@Composable
fun DecadesAndGenresCard(
    decades: List<DecadeStat>,
    genres: List<GenreStat>,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    val primary = MaterialTheme.colorScheme.primary
    val trackBg = MaterialTheme.colorScheme.surfaceContainerHigh

    VaultCard(modifier = modifier.fillMaxWidth().testTag("insights_decades_genres")) {
        Text(stringResource(Res.string.insights_decades_genres), style = MaterialTheme.typography.titleMedium)
        if (decades.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(Res.string.insights_decades_heading),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            val maxDecade = decades.maxOf { it.plays }.coerceAtLeast(1)
            val decadesCd = decades.joinToString(", ") { "${it.decade}: ${it.plays} plays" }
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .semantics { contentDescription = "Release decades histogram. $decadesCd" },
            ) {
                Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                    val slotW = size.width / decades.size
                    val barW = (slotW * 0.52f).coerceAtLeast(12f)
                    decades.forEachIndexed { idx, stat ->
                        val barH = (size.height * (stat.plays.toFloat() / maxDecade)).coerceAtLeast(8f)
                        val left = idx * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = semantics.info,
                            topLeft = Offset(left, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(6f, 6f),
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.SpaceAround, modifier = Modifier.fillMaxWidth()) {
                decades.forEach { stat ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stat.decade, style = vaultMetricNumberStyle(sizeSp = 11f, weight = FontWeight.Medium))
                        Text(
                            text = "${stat.plays}",
                            style = vaultMetricNumberStyle(sizeSp = 11f),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (genres.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.insights_genres_heading),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val totalGenrePlays = genres.sumOf { it.plays }.coerceAtLeast(1)
                genres.forEach { stat ->
                    val share = (stat.plays.toFloat() / totalGenrePlays).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stat.genre,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${stat.plays} · ${(share * 100f).roundToInt()}%",
                                style = vaultMetricNumberStyle(sizeSp = 11f),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(VaultRadii.Hairline))
                                    .background(trackBg),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth(share.coerceIn(0.04f, 1f))
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(VaultRadii.Hairline))
                                        .background(primary),
                            )
                        }
                    }
                }
            }
        }
    }
}
