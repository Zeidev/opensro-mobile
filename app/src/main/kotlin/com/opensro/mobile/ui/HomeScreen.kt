package com.opensro.mobile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opensro.mobile.model.BotScriptMode
import com.opensro.mobile.session.BotTelemetry
import java.math.BigInteger

/** Full-screen start dashboard shown over the loading game until the player enters the world view. */
@Composable
fun HomeDashboard(
    model: GameModel,
    onEnterGame: () -> Unit,
) {
    val t = model.telemetry
    val haptics = rememberHaptics()
    val settings = model.settings

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1A26), SroColors.Background, Color(0xFF070C11))))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "ZEI",
                            style = MaterialTheme.typography.headlineSmall,
                            color = SroColors.GoldPrimary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp,
                        )
                        Text("OpenSRO Mobile", style = MaterialTheme.typography.titleSmall, color = SroColors.TextMuted)
                    }
                    Text("Your bot's command center", style = MaterialTheme.typography.bodySmall, color = SroColors.TextMuted)
                }
                DashboardStatusChip(t)
                Spacer(Modifier.width(10.dp))
                IconButton(onClick = {
                    haptics.tap()
                    model.homeVisible = false
                    model.panelPage = PanelPage.BOT
                    model.panelOpen = true
                }) {
                    Icon(Icons.Filled.Settings, contentDescription = "Control panel", tint = SroColors.TextMuted)
                }
                FilledTonalButton(
                    onClick = { haptics.tap(); onEnterGame() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(44.dp),
                ) { Text("Enter game", fontWeight = FontWeight.SemiBold) }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1.08f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    CharacterCard(model, t)
                    QuickActions(model, t, onEnterGame)
                    PanelTiles(model)
                }
                Column(Modifier.weight(0.92f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SessionCard(t)
                    DashboardActivityCard(model)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DashboardStatusChip(t: BotTelemetry?) {
    val (label, color) = when {
        t == null || !t.botLoaded -> "Game loading" to SroColors.IceSecondary
        !t.inWorld -> "Not in world" to SroColors.GoldPrimary
        t.isDead -> "Dead" to SroColors.Danger
        t.running -> "Botting" to SroColors.Success
        else -> "Paused" to SroColors.TextMuted
    }
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(color))
            Text(label, style = MaterialTheme.typography.labelMedium, color = SroColors.TextPrimary)
        }
    }
}

@Composable
private fun CharacterCard(model: GameModel, t: BotTelemetry?) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SroColors.Surface,
        border = BorderStroke(1.dp, SroColors.Outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(SroColors.GoldPrimary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        t?.charName?.take(1)?.uppercase().orEmpty().ifBlank { "?" },
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = SroColors.GoldPrimary,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        t?.charName?.ifBlank { "No character" } ?: "Waiting for the game",
                        style = MaterialTheme.typography.headlineSmall,
                        color = SroColors.TextPrimary,
                    )
                    val subtitle = buildString {
                        if ((t?.level ?: 0) > 0) append("Level ${t?.level} · ")
                        append(
                            t?.stateText?.ifBlank { if (t?.running == true) "Running" else "Idle" }
                                ?: "Loading the game client…",
                        )
                    }
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = SroColors.TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardVitals("HP", t?.hpPct ?: -1, SroColors.Hp, Modifier.weight(1f))
                DashboardVitals("MP", t?.mpPct ?: -1, SroColors.Mp, Modifier.weight(1f))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardPill("Location", locationLabel(t), Modifier.weight(1f))
                DashboardPill("Gold", t?.let { Format.compact(it.gold) } ?: "—", Modifier.weight(1f))
                DashboardPill("Hunting", t?.spotSummary?.takeIf { it.isNotBlank() } ?: "—", Modifier.weight(1.2f))
            }
        }
    }
}

private fun locationLabel(t: BotTelemetry?): String {
    val town = t?.currentTown?.trim().orEmpty()
    return town.ifBlank { if (t?.inWorld == true) "In the field" else "—" }
}

@Composable
private fun DashboardVitals(label: String, pct: Int, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SroColors.TextMuted)
            Text(
                if (pct >= 0) "$pct%" else "—",
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold,
            )
        }
        LinearProgressIndicator(
            progress = { if (pct >= 0) pct.coerceIn(0, 100) / 100f else 0f },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = SroColors.SurfaceHigh,
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun DashboardPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(14.dp), color = SroColors.SurfaceVariant) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SroColors.TextMuted)
            Text(
                value,
                style = MaterialTheme.typography.bodySmall,
                color = SroColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickActions(model: GameModel, t: BotTelemetry?, onEnterGame: () -> Unit) {
    val haptics = rememberHaptics()
    val settings = model.settings
    if (settings.botScriptMode == BotScriptMode.OFF) {
        DashboardCard("ZEI is off") {
            Text(
                "Turn the bot on in settings to farm automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = SroColors.TextMuted,
            )
            Button(
                onClick = { model.updateSettings(settings.copy(botScriptMode = BotScriptMode.NIX)) },
                colors = ButtonDefaults.buttonColors(containerColor = SroColors.GoldPrimary, contentColor = Color(0xFF1B1405)),
                shape = RoundedCornerShape(14.dp),
            ) { Text("Turn on ZEI", fontWeight = FontWeight.SemiBold) }
        }
        return
    }
    val ready = t != null && t.botLoaded && t.inWorld
    if (!ready) {
        DashboardCard(if (t == null || !t.botLoaded) "Waiting for the game" else "Sign in required") {
            Text(
                if (t == null || !t.botLoaded) "ZEI starts when the game page finishes loading."
                else "Log in and pick a character to control the bot from here.",
                style = MaterialTheme.typography.bodySmall,
                color = SroColors.TextMuted,
            )
            FilledTonalButton(onClick = onEnterGame, shape = RoundedCornerShape(14.dp)) { Text("Enter game") }
        }
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = { model.toggleBot(haptics) },
            modifier = Modifier.weight(1.4f).height(52.dp),
            colors = if (t.running) {
                ButtonDefaults.buttonColors(containerColor = SroColors.SurfaceHigh, contentColor = SroColors.TextPrimary)
            } else {
                ButtonDefaults.buttonColors(containerColor = SroColors.GoldPrimary, contentColor = Color(0xFF1B1405))
            },
            shape = RoundedCornerShape(16.dp),
        ) { Text(if (t.running) "Stop bot" else "Start bot", fontWeight = FontWeight.SemiBold) }
        FilledTonalButton(
            onClick = { haptics.tap(); model.goToTown() },
            modifier = Modifier.weight(0.8f).height(52.dp),
            shape = RoundedCornerShape(16.dp),
        ) { Text("Town") }
        OutlinedButton(
            onClick = {
                haptics.tap()
                model.homeVisible = false
                model.panelPage = PanelPage.FARM
                model.panelOpen = true
            },
            modifier = Modifier.weight(0.9f).height(52.dp),
            shape = RoundedCornerShape(16.dp),
        ) { Text("Farm") }
    }
}

@Composable
private fun DashboardCard(title: String?, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SroColors.Surface,
        border = BorderStroke(1.dp, SroColors.Outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (title != null) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = SroColors.TextPrimary)
            }
            content()
        }
    }
}

@Composable
private fun SessionCard(t: BotTelemetry?) {
    val gold = t?.sessionGold ?: BigInteger.ZERO
    val xp = t?.sessionXp ?: BigInteger.ZERO
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SroColors.Surface,
        border = BorderStroke(1.dp, SroColors.Outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("This session", style = MaterialTheme.typography.titleMedium, color = SroColors.TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Gold", if (t != null) "+" + Format.compact(gold) else "—", t?.perHour(gold)?.let { Format.compact(it) + " / h" })
                StatTile("Kills", t?.kills?.toString() ?: "—", t?.killsPerHour()?.let { "$it / h" })
                StatTile("XP", if (t != null) Format.compact(xp) else "—", t?.perHour(xp)?.let { Format.compact(it) + " / h" })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Items", t?.items?.toString() ?: "—", if ((t?.sox ?: 0) > 0) "${t?.sox} SoX" else null)
                StatTile("Bag", if (t != null) "${t.freeBag} free" else "—", null)
                StatTile("Time", if (t != null) Format.duration(t.sessionMs) else "—", if ((t?.deaths ?: 0) > 0) "${t?.deaths} deaths" else null)
            }
        }
    }
}

@Composable
private fun DashboardActivityCard(model: GameModel) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SroColors.Surface,
        border = BorderStroke(1.dp, SroColors.Outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Recent activity", style = MaterialTheme.typography.titleMedium, color = SroColors.TextPrimary)
            if (model.recentEvents.isEmpty()) {
                Text(
                    "Bot events, deaths and messages will appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SroColors.TextMuted,
                )
            }
            model.recentEvents.take(5).forEach { event ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusDot(
                        when (event.level.lowercase()) {
                            "danger", "error" -> SroColors.Danger
                            "warn", "warning" -> SroColors.GoldPrimary
                            else -> SroColors.IceSecondary
                        },
                    )
                    Text(
                        event.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = SroColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun PanelTiles(model: GameModel) {
    val haptics = rememberHaptics()
    val tiles = listOf(
        Triple(PanelPage.BOT, "Bot", Icons.Filled.Face),
        Triple(PanelPage.FARM, "Farm", Icons.Filled.LocationOn),
        Triple(PanelPage.CONTROLS, "Controls", Icons.Filled.Build),
        Triple(PanelPage.DISPLAY, "Display", Icons.Filled.Settings),
        Triple(PanelPage.SYSTEM, "System", Icons.Filled.Info),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        tiles.forEach { (page, label, icon) ->
            DashboardTile(label, icon, Modifier.weight(1f)) {
                haptics.tap()
                model.homeVisible = false
                model.panelPage = page
                model.panelOpen = true
            }
        }
    }
}

@Composable
private fun DashboardTile(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = SroColors.SurfaceVariant,
        border = BorderStroke(1.dp, SroColors.Outline),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = label, tint = SroColors.GoldPrimary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = SroColors.TextPrimary)
        }
    }
}
