package kz.technoyurta.jarvishome

import android.content.Context
import androidx.compose.ui.platform.LocalContext
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val Background = Color(0xFF090B0F)
private val SurfaceDark = Color(0xFF12161D)
private val Elevated = Color(0xFF1A2029)
private val Border = Color(0xFF29313B)
private val Red = Color(0xFFFF343F)
private val Gold = Color(0xFFD6B36A)
private val Turquoise = Color(0xFF35D6CC)
private val TextPrimary = Color(0xFFF0F1F3)
private val TextSecondary = Color(0xFFA3ABB6)

private enum class AppTab { HOME, ROOMS, DISCOVERY, SCENES, HISTORY, SETTINGS }

class MainActivity : ComponentActivity() {
    private lateinit var graph: AppGraph

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        graph = AppGraph(applicationContext)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Red,
                    secondary = Gold,
                    tertiary = Turquoise,
                    background = Background,
                    surface = SurfaceDark,
                    onBackground = TextPrimary,
                    onSurface = TextPrimary
                )
            ) {
                JarvisHomeApp(
                    graph = graph,
                    context = this,
                    selectedLanguage = AppLocale.getLanguage(this),
                    onLanguageSelected = { language ->
                        if (language != AppLocale.getLanguage(this)) {
                            AppLocale.setLanguage(this, language)
                            recreate()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun JarvisHomeApp(
    graph: AppGraph,
    context: Context,
    selectedLanguage: String,
    onLanguageSelected: (String) -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var showVoiceInfo by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Background,
        bottomBar = {
            NavigationBar(containerColor = SurfaceDark, contentColor = TextPrimary) {
                val tabs = listOf(
                    Triple(AppTab.HOME, stringResource(R.string.nav_home), Icons.Filled.Home),
                    Triple(AppTab.ROOMS, stringResource(R.string.nav_rooms), Icons.Filled.MeetingRoom),
                    Triple(AppTab.SCENES, stringResource(R.string.nav_scenes), Icons.Filled.AutoAwesome),
                    Triple(AppTab.HISTORY, stringResource(R.string.nav_history), Icons.Filled.History),
                    Triple(AppTab.SETTINGS, stringResource(R.string.nav_settings), Icons.Filled.Settings)
                )
                tabs.forEach { (tab, label, icon) ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, maxLines = 1, fontSize = 10.sp) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                AppTab.HOME -> HomeScreen(
                    selectedLanguage = selectedLanguage,
                    onLanguageSelected = onLanguageSelected,
                    onOpenRooms = { selectedTab = AppTab.ROOMS },
                    onOpenDiscovery = { selectedTab = AppTab.DISCOVERY },
                    onOpenScenes = { selectedTab = AppTab.SCENES },
                    onVoiceClick = { showVoiceInfo = true }
                )
                AppTab.ROOMS -> RoomsScreen(onFindDevices = { selectedTab = AppTab.DISCOVERY })
                AppTab.DISCOVERY -> DiscoveryScreen(graph)
                AppTab.SCENES -> AutomationScenesScreen(graph, selectedLanguage)
                AppTab.HISTORY -> HistoryScreen()
                AppTab.SETTINGS -> SettingsScreen(
                    selectedLanguage = selectedLanguage,
                    onLanguageSelected = onLanguageSelected,
                    presenceContent = { PresenceSettingsCard(context, selectedLanguage) }
                )
            }
        }
    }

    if (showVoiceInfo) {
        AlertDialog(
            onDismissRequest = { showVoiceInfo = false },
            containerColor = Elevated,
            title = { Text(stringResource(R.string.feature_not_ready_title), color = Gold) },
            text = { Text(stringResource(R.string.feature_not_ready_voice), color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { showVoiceInfo = false }) {
                    Text(stringResource(R.string.action_understood), color = Red)
                }
            }
        )
    }

}

@Composable
private fun HomeScreen(
    selectedLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onOpenRooms: () -> Unit,
    onOpenDiscovery: () -> Unit,
    onOpenScenes: () -> Unit,
    onVoiceClick: () -> Unit
) {
    ScreenColumn {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(stringResource(R.string.brand_label), color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text(stringResource(R.string.app_name), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            LanguageSwitch(selectedLanguage, onLanguageSelected)
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(stringResource(R.string.home_title), color = TextPrimary, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.home_subtitle), color = TextSecondary, fontSize = 14.sp, lineHeight = 20.sp)
        }

        CardPanel {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDiscovery)
            ) {
                Icon(Icons.Filled.Wifi, contentDescription = null, tint = Turquoise)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.network_status_title), color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.network_status_unknown), color = TextSecondary, fontSize = 12.sp)
                    Text(stringResource(R.string.network_status_tap), color = Turquoise, fontSize = 10.sp)
                }
                StateTag(stringResource(R.string.status_not_checked), Gold)
            }
            Divider(color = Border)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = Gold)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.local_center_title), color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.local_center_not_running), color = TextSecondary, fontSize = 12.sp)
                }
                StateTag(stringResource(R.string.status_setup), Gold)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth().border(1.dp, Red.copy(alpha = 0.55f), RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(76.dp).border(1.5.dp, Red, CircleShape).background(Red.copy(alpha = 0.08f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("J", color = TextPrimary, fontSize = 38.sp, fontWeight = FontWeight.Light)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.jarvis_label), color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text(stringResource(R.string.jarvis_setup_title), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp)
                    Text(stringResource(R.string.jarvis_setup_description), color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
            Button(
                onClick = onVoiceClick,
                modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 18.dp).height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Red, contentColor = Color.White)
            ) {
                Icon(Icons.Filled.Mic, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.voice_preview_action), fontWeight = FontWeight.SemiBold)
            }
        }

        SectionHeader(stringResource(R.string.section_scenes), stringResource(R.string.scenes_setup_hint), onClick = onOpenScenes)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ScenarioTile(Modifier.weight(1f), stringResource(R.string.scene_home), stringResource(R.string.scene_home_hint), Turquoise, onOpenScenes)
            ScenarioTile(Modifier.weight(1f), stringResource(R.string.scene_away), stringResource(R.string.scene_away_hint), Gold, onOpenScenes)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ScenarioTile(Modifier.weight(1f), stringResource(R.string.scene_movie), stringResource(R.string.scene_movie_hint), Red, onOpenScenes)
            ScenarioTile(Modifier.weight(1f), stringResource(R.string.scene_night), stringResource(R.string.scene_night_hint), Color(0xFF9C8BE8), onOpenScenes)
        }

        SectionHeader(stringResource(R.string.section_rooms), stringResource(R.string.rooms_empty_count), onClick = onOpenRooms)
        CardPanel {
            Text(stringResource(R.string.rooms_empty_title), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.rooms_empty_description), color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
            OutlinedButton(onClick = onOpenRooms, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Filled.MeetingRoom, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_open_rooms))
            }
        }
        Text(stringResource(R.string.footer_local_first), color = TextSecondary, fontSize = 10.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun DiscoveryScreen(graph: AppGraph) {
    val context = LocalContext.current
    val networkDiagnostics = remember(context) { kz.technoyurta.jarvishome.data.platform.network.LanNetworkInspector.read(context) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val services = remember { androidx.compose.runtime.mutableStateListOf<kz.technoyurta.jarvishome.data.platform.network.DiscoveredLanService>() }
    val ssdpDevices = remember { androidx.compose.runtime.mutableStateListOf<kz.technoyurta.jarvishome.data.platform.network.DiscoveredSsdpDevice>() }
    var scanning by rememberSaveable { mutableStateOf(false) }
    var progress by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<String?>(null) }
    ScreenColumn {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.discovery_title), color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.discovery_subtitle), color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
            }
            StateTag(if (scanning) stringResource(R.string.discovery_scanning) else stringResource(R.string.discovery_ready), if (scanning) Turquoise else Gold)
        }
        CardPanel {
            Text(stringResource(R.string.network_diagnostics_title), color = Gold, fontWeight = FontWeight.SemiBold)
            val transportLabel = when (networkDiagnostics.transport) {
                kz.technoyurta.jarvishome.data.platform.network.LanNetworkDiagnostics.Transport.WIFI -> stringResource(R.string.network_transport_wifi)
                kz.technoyurta.jarvishome.data.platform.network.LanNetworkDiagnostics.Transport.ETHERNET -> stringResource(R.string.network_transport_ethernet)
                kz.technoyurta.jarvishome.data.platform.network.LanNetworkDiagnostics.Transport.CELLULAR -> stringResource(R.string.network_transport_cellular)
                kz.technoyurta.jarvishome.data.platform.network.LanNetworkDiagnostics.Transport.OTHER -> stringResource(R.string.network_transport_other)
                else -> stringResource(R.string.network_transport_none)
            }
            Text(stringResource(R.string.network_transport_label, transportLabel), color = TextPrimary, fontSize = 13.sp)
            Text(
                stringResource(R.string.network_internet_label, if (networkDiagnostics.internetValidated) stringResource(R.string.network_internet_yes) else stringResource(R.string.network_internet_no)),
                color = TextSecondary, fontSize = 12.sp
            )
            Text(stringResource(R.string.network_addresses_label), color = TextSecondary, fontSize = 12.sp)
            Text(networkDiagnostics.localAddresses.joinToString().ifBlank { stringResource(R.string.network_addresses_unknown) }, color = TextPrimary, fontSize = 12.sp)
            Text(stringResource(R.string.network_internet_not_required), color = Turquoise, fontSize = 11.sp, lineHeight = 16.sp)
        }

        CardPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Wifi, tint = Turquoise, contentDescription = null, modifier = Modifier.size(28.dp))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(stringResource(R.string.discovery_local_only), color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.discovery_local_only_hint), color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
            Button(onClick = {
                if (!scanning) {
                    services.clear(); ssdpDevices.clear(); result = null; scanning = true
                    scope.launch {
                        try {
                            val found = graph.discoveryScanner.scan(
                                onProgress = { p -> progress = "${p.index}/${p.total} • ${p.currentType}" },
                                onService = { item ->
                                    if (services.none { it.identity == item.identity }) services.add(item)
                                }
                            )
                            val upnpFound = graph.ssdpScanner.scan(
                                onProgress = { label -> progress = label },
                                onDevice = { device ->
                                    if (ssdpDevices.none { it.identity == device.identity }) ssdpDevices.add(device)
                                }
                            )
                            result = if (found.isEmpty() && upnpFound.isEmpty()) "EMPTY" else "FOUND"
                        } catch (_: SecurityException) { result = "PERMISSION" }
                        catch (_: Exception) { result = "ERROR" }
                        finally { scanning = false; progress = null }
                    }
                }
            }, enabled = !scanning, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Red), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Filled.Search, contentDescription = null); Spacer(Modifier.width(8.dp))
                Text(if (scanning) stringResource(R.string.discovery_scanning) else stringResource(R.string.discovery_start), fontWeight = FontWeight.SemiBold)
            }
            if (scanning) {
                Text(progress ?: stringResource(R.string.discovery_preparing), color = Turquoise, fontSize = 12.sp)
                androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Turquoise)
            }
            result?.let { value ->
                val message = when(value) {
                    "EMPTY" -> stringResource(R.string.discovery_empty)
                    "FOUND" -> stringResource(R.string.discovery_finished)
                    "PERMISSION" -> stringResource(R.string.discovery_permission_error)
                    else -> stringResource(R.string.discovery_error)
                }
                Text(message, color = if (value == "ERROR" || value == "PERMISSION") Red else TextSecondary, fontSize = 13.sp, lineHeight = 18.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.discovery_results), color = Gold, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Spacer(Modifier.weight(1f)); StateTag((services.size + ssdpDevices.size).toString(), Turquoise)
        }
        if (services.isEmpty() && ssdpDevices.isEmpty()) CardPanel {
            Icon(Icons.Filled.Devices, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(28.dp))
            Text(stringResource(R.string.discovery_no_results_title), color = TextPrimary, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.discovery_no_results_hint), color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
        } else services.forEach { item -> CardPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Devices, tint = Turquoise, contentDescription = null)
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(item.serviceName, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Text(item.serviceType, color = TextSecondary, fontSize = 11.sp)
                }
                StateTag(stringResource(R.string.discovery_found_tag), Turquoise)
            }
            Text(item.endpoint, color = TextPrimary, fontSize = 13.sp)
            Text(stringResource(R.string.discovery_not_paired), color = Gold, fontSize = 11.sp)
        } }
        if (ssdpDevices.isNotEmpty()) {
            Text(stringResource(R.string.discovery_upnp_section), color = Gold, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            ssdpDevices.forEach { device -> CardPanel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Devices, tint = Turquoise, contentDescription = null)
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(device.searchTarget, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        Text(device.sourceAddress, color = TextSecondary, fontSize = 11.sp)
                    }
                    StateTag(stringResource(R.string.discovery_found_tag), Turquoise)
                }
                device.server?.let { Text(it, color = TextSecondary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                device.location?.let { Text(it, color = TextPrimary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                Text(stringResource(R.string.discovery_not_paired), color = Gold, fontSize = 11.sp)
            } }
        }
        Text(stringResource(R.string.discovery_compatibility_note), color = TextSecondary, fontSize = 11.sp, lineHeight = 16.sp)
    }
}
@Composable
private fun RoomsScreen(onFindDevices: () -> Unit) {
    ScreenColumn {
        ScreenTitle(stringResource(R.string.rooms_title), stringResource(R.string.rooms_subtitle))
        CardPanel {
            Icon(Icons.Filled.MeetingRoom, contentDescription = null, tint = Gold, modifier = Modifier.size(30.dp))
            Text(stringResource(R.string.rooms_empty_title), color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.rooms_empty_description), color = TextSecondary, fontSize = 14.sp, lineHeight = 20.sp)
            Text(stringResource(R.string.discovery_separate_note), color = Gold, fontSize = 12.sp, lineHeight = 17.sp)
            Button(onClick = onFindDevices, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Red), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Filled.Search, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_discover_devices))
            }
        }
    }
}

@Composable
private fun ScenesScreen() {
    ScreenColumn {
        ScreenTitle(stringResource(R.string.scenes_title), stringResource(R.string.scenes_screen_subtitle))
        ScenarioLarge(stringResource(R.string.scene_home), stringResource(R.string.scene_home_hint), Turquoise)
        ScenarioLarge(stringResource(R.string.scene_away), stringResource(R.string.scene_away_hint), Gold)
        ScenarioLarge(stringResource(R.string.scene_movie), stringResource(R.string.scene_movie_hint), Red)
        ScenarioLarge(stringResource(R.string.scene_night), stringResource(R.string.scene_night_hint), Color(0xFF9C8BE8))
        Text(stringResource(R.string.scenes_not_executable_yet), color = TextSecondary, fontSize = 12.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun HistoryScreen() {
    ScreenColumn {
        ScreenTitle(stringResource(R.string.history_title), stringResource(R.string.history_subtitle))
        CardPanel {
            Icon(Icons.Filled.History, contentDescription = null, tint = Gold, modifier = Modifier.size(30.dp))
            Text(stringResource(R.string.history_empty_title), color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.history_empty_description), color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

@Composable
private fun SettingsScreen(
    selectedLanguage: String,
    onLanguageSelected: (String) -> Unit,
    presenceContent: @Composable () -> Unit
) {
    ScreenColumn {
        ScreenTitle(stringResource(R.string.settings_title), stringResource(R.string.settings_subtitle))
        CardPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Language, tint = Gold, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_language), color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.settings_language_hint), color = TextSecondary, fontSize = 12.sp)
                }
                LanguageSwitch(selectedLanguage, onLanguageSelected)
            }
        }
        presenceContent()
        CardPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Shield, tint = Turquoise, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.settings_privacy), color = TextPrimary, fontWeight = FontWeight.SemiBold)
            }
            Text(stringResource(R.string.settings_privacy_description), color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
        }
        CardPanel {
            Text(stringResource(R.string.settings_about), color = Gold, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.settings_about_description), color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

@Composable
private fun ScreenColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = { content() }
    )
}

@Composable
private fun ScreenTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = TextPrimary, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = TextSecondary, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

@Composable
private fun CardPanel(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun SectionHeader(title: String, detail: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Text(detail, color = TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ScenarioTile(modifier: Modifier, title: String, subtitle: String, accent: Color, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(8.dp).background(accent, CircleShape))
            Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 19.sp)
            Text(subtitle, color = TextSecondary, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun ScenarioLarge(title: String, subtitle: String, accent: Color) {
    CardPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(accent, CircleShape))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
            }
            Text(stringResource(R.string.status_not_configured), color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StateTag(text: String, color: Color) {
    Box(Modifier.background(color.copy(alpha = 0.12f), RoundedCornerShape(50)).padding(horizontal = 9.dp, vertical = 6.dp)) {
        Text(text, color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun LanguageSwitch(selectedLanguage: String, onLanguageSelected: (String) -> Unit) {
    Row(Modifier.background(Elevated, RoundedCornerShape(50)).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        LanguageOption("RU", selectedLanguage == "ru") { onLanguageSelected("ru") }
        LanguageOption("KZ", selectedLanguage == "kk") { onLanguageSelected("kk") }
    }
}

@Composable
private fun LanguageOption(label: String, selected: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = if (selected) Color.White else TextSecondary),
        modifier = Modifier.background(if (selected) Red else Color.Transparent, RoundedCornerShape(50))
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
