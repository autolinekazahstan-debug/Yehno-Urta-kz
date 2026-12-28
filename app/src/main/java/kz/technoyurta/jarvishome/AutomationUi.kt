package kz.technoyurta.jarvishome

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kz.technoyurta.jarvishome.core.model.Automation
import kz.technoyurta.jarvishome.core.model.AutomationTrigger
import kz.technoyurta.jarvishome.core.model.ControlStatus
import kz.technoyurta.jarvishome.core.model.SceneAction
import kz.technoyurta.jarvishome.core.runtime.RuleEngine
import kz.technoyurta.jarvishome.core.runtime.RuleExecutionResult
import kz.technoyurta.jarvishome.data.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private val UiText = Color(0xFFF0F1F3)
private val UiMuted = Color(0xFFA3ABB6)
private val UiPanel = Color(0xFF12161D)
private val UiBorder = Color(0xFF29313B)
private val UiRed = Color(0xFFFF343F)
private val UiGold = Color(0xFFD6B36A)
private val UiTeal = Color(0xFF35D6CC)

@Composable
fun AutomationScenesScreen(graph: AppGraph, language: String) {
    val rules by graph.automationRepository.observeRules().collectAsState(initial = emptyList())
    val devices by graph.deviceRepository.observeDevices().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<Automation?>(null) }
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var feedback by rememberSaveable { mutableStateOf<String?>(null) }
    val kk = language == "kk"

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(if (kk) "Сценарийлер" else "Сценарии", color = UiText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(if (kk) "Ережелер телефонда сақталады. Әрекеттер тек расталған құрылғыларға жіберіледі." else "Правила хранятся на телефоне. Команды отправляются только проверенным устройствам.", color = UiMuted, fontSize = 13.sp)
        }
        Button(
            onClick = { editing = null; showEditor = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = UiRed),
            shape = RoundedCornerShape(14.dp)
        ) { Text(if (kk) "＋ Жаңа сценарий" else "＋ Новый сценарий", color = Color.White, fontWeight = FontWeight.SemiBold) }

        if (rules.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = UiPanel), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Box(Modifier.size(38.dp).background(UiGold.copy(alpha = .12f), CircleShape), contentAlignment = Alignment.Center) {
                        Text("J", color = UiGold, fontSize = 22.sp, fontWeight = FontWeight.Light)
                    }
                    Text(if (kk) "Әзірге сценарий жоқ" else "Пока нет сценариев", color = UiText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text(if (kk) "Бірінші ережені жасаңыз. Құрылғы қосылмаған болса, оны әзірге өшірулі жоба ретінде сақтауға болады." else "Создайте первое правило. Если управляемых устройств пока нет, его можно сохранить как выключенный черновик.", color = UiMuted, fontSize = 13.sp)
                }
            }
        }

        rules.forEach { rule ->
            val triggerLabel = when (rule.trigger.type) {
                RuleEngine.MANUAL_TRIGGER -> if (kk) "Қолмен" else "Вручную"
                RuleEngine.WIFI_HOME_TRIGGER -> if (kk) "Үй Wi-Fi желісіне қосылғанда" else "При подключении к домашнему Wi-Fi"
                RuleEngine.WIFI_AWAY_TRIGGER -> if (kk) "Үй Wi-Fi желісінен ажыратылғанда" else "При отключении от домашнего Wi-Fi"
                else -> rule.trigger.type
            }
            Card(colors = CardDefaults.cardColors(containerColor = UiPanel), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).background(if (rule.enabled) UiTeal else UiGold, CircleShape))
                        Spacer(Modifier.size(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(rule.name, color = UiText, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Text(triggerLabel, color = UiMuted, fontSize = 11.sp)
                        }
                        Switch(
                            checked = rule.enabled,
                            enabled = rule.actions.isNotEmpty(),
                            onCheckedChange = { enabled ->
                                scope.launch(Dispatchers.IO) { graph.automationRepository.setEnabled(rule.id, enabled) }
                            }
                        )
                    }
                    Divider(color = UiBorder)
                    Text(
                        if (rule.actions.isEmpty()) {
                            if (kk) "Әрекеттер жоқ · құрылғы қосылғаннан кейін өңдеңіз" else "Нет действий · добавьте управляемое устройство после подключения"
                        } else {
                            if (kk) "Әрекет саны: ${rule.actions.size}" else "Действий: ${rule.actions.size}"
                        },
                        color = if (rule.actions.isEmpty()) UiGold else UiMuted,
                        fontSize = 12.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val result = runCatching { withContext(Dispatchers.IO) { graph.ruleEngine.runManually(rule.id) } }.getOrElse {
                                        feedback = if (kk) "Сценарийді тексеру қатесі." else "Не удалось проверить сценарий."
                                        return@launch
                                    }
                                    feedback = result.toUiMessage(kk)
                                }
                            },
                            enabled = rule.actions.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) { Text(if (kk) "Тексеру" else "Проверить") }
                        OutlinedButton(onClick = { editing = rule; showEditor = true }, modifier = Modifier.weight(1f)) {
                            Text(if (kk) "Өңдеу" else "Изменить")
                        }
                        TextButton(onClick = {
                            scope.launch(Dispatchers.IO) { graph.automationRepository.delete(rule.id) }
                        }) { Text(if (kk) "Жою" else "Удалить", color = UiRed) }
                    }
                }
            }
        }

        feedback?.let { message ->
            Card(colors = CardDefaults.cardColors(containerColor = UiPanel), shape = RoundedCornerShape(14.dp)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(message, color = UiGold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { feedback = null }) { Text("OK", color = UiRed) }
                }
            }
        }
    }

    if (showEditor) {
        AutomationEditorDialog(
            initial = editing,
            devices = devices.filter { it.controlStatus == ControlStatus.CONTROLLABLE && it.capabilities.isNotEmpty() },
            language = language,
            onDismiss = { showEditor = false },
            onSave = { rule ->
                scope.launch {
                    val saved = runCatching {
                        withContext(Dispatchers.IO) { graph.automationRepository.save(rule, System.currentTimeMillis()) }
                    }
                    if (saved.isSuccess) {
                        showEditor = false
                        editing = null
                    } else {
                        feedback = if (kk) "Сценарийді сақтау мүмкін болмады." else "Не удалось сохранить сценарий."
                    }
                }
            }
        )
    }
}

@Composable
private fun AutomationEditorDialog(
    initial: Automation?,
    devices: List<kz.technoyurta.jarvishome.core.model.Device>,
    language: String,
    onDismiss: () -> Unit,
    onSave: (Automation) -> Unit
) {
    val kk = language == "kk"
    var name by rememberSaveable(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var trigger by rememberSaveable(initial?.id) { mutableStateOf(initial?.trigger?.type ?: RuleEngine.MANUAL_TRIGGER) }
    var selectedDevice by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.actions?.firstOrNull()?.deviceId ?: devices.firstOrNull()?.id.orEmpty())
    }
    val selectedDeviceModel = devices.firstOrNull { it.id == selectedDevice }
    var selectedCapability by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.actions?.firstOrNull()?.capabilityKey ?: selectedDeviceModel?.capabilities?.firstOrNull()?.key.orEmpty())
    }
    var parameterValue by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.actions?.firstOrNull()?.parameters?.get("value").orEmpty())
    }
    val canCreateAction = selectedDeviceModel?.capabilities?.any { it.key == selectedCapability } == true

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UiPanel,
        title = { Text(if (kk) "Сценарийді баптау" else "Настройка сценария", color = UiGold, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (kk) "Атауы" else "Название") }, singleLine = true)
                Text(if (kk) "Іске қосу шарты" else "Условие запуска", color = UiText, fontWeight = FontWeight.SemiBold)
                listOf(
                    RuleEngine.MANUAL_TRIGGER to if (kk) "Қолмен" else "Вручную",
                    RuleEngine.WIFI_HOME_TRIGGER to if (kk) "Үй Wi-Fi желісіне қосылғанда" else "При подключении к домашнему Wi-Fi",
                    RuleEngine.WIFI_AWAY_TRIGGER to if (kk) "Үй Wi-Fi желісінен ажыратылғанда" else "При отключении от домашнего Wi-Fi"
                ).forEach { (value, label) ->
                    Row(Modifier.fillMaxWidth().clickable { trigger = value }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = trigger == value, onClick = { trigger = value })
                        Text(label, color = UiText, fontSize = 12.sp)
                    }
                }
                Divider(color = UiBorder)
                Text(if (kk) "Әрекет" else "Действие", color = UiText, fontWeight = FontWeight.SemiBold)
                if (devices.isEmpty()) {
                    Text(if (kk) "Басқарылатын құрылғылар әлі қосылмаған. Сценарий өшірулі жоба ретінде сақталады." else "Управляемых устройств пока нет. Сценарий сохранится выключенным черновиком.", color = UiGold, fontSize = 12.sp)
                } else {
                    devices.forEach { device ->
                        Row(Modifier.fillMaxWidth().clickable {
                            selectedDevice = device.id
                            selectedCapability = device.capabilities.firstOrNull()?.key.orEmpty()
                        }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selectedDevice == device.id, onClick = {
                                selectedDevice = device.id
                                selectedCapability = device.capabilities.firstOrNull()?.key.orEmpty()
                            })
                            Text(device.name, color = UiText, fontSize = 12.sp)
                        }
                    }
                    selectedDeviceModel?.capabilities?.forEach { capability ->
                        Row(Modifier.fillMaxWidth().clickable { selectedCapability = capability.key }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selectedCapability == capability.key, onClick = { selectedCapability = capability.key })
                            Text(capability.label, color = UiMuted, fontSize = 12.sp)
                        }
                    }
                    OutlinedTextField(
                        value = parameterValue,
                        onValueChange = { parameterValue = it },
                        label = { Text(if (kk) "Қосымша value параметрі (міндетті емес)" else "Параметр value (необязательно)") },
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val actions = if (canCreateAction) {
                        val previousParameters = initial?.actions?.firstOrNull()?.parameters.orEmpty()
                        val parameters = if (parameterValue.isBlank()) previousParameters else previousParameters + ("value" to parameterValue)
                        listOf(SceneAction(selectedDevice, selectedCapability, parameters)) + initial?.actions.orEmpty().drop(1)
                    } else initial?.actions.orEmpty()
                    onSave(
                        Automation(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            trigger = AutomationTrigger(trigger, initial?.trigger?.configuration.orEmpty()),
                            conditions = initial?.conditions.orEmpty(),
                            actions = actions,
                            enabled = if (actions.isEmpty()) false else (initial?.enabled ?: true)
                        )
                    )
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = UiRed)
            ) { Text(if (kk) "Сақтау" else "Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (kk) "Болдырмау" else "Отмена", color = UiMuted) } }
    )
}

@Composable
fun PresenceSettingsCard(context: Context, language: String) {
    val kk = language == "kk"
    val preferences = remember(context) { AppPreferences(context) }
    val presenceFlow = remember(preferences) { preferences.observePresence() }
    var ssid by rememberSaveable { mutableStateOf(preferences.homeSsid) }
    val presence by presenceFlow.collectAsState(initial = preferences.presenceSnapshot())
    val monitoring = presence.monitoring
    var message by rememberSaveable { mutableStateOf<String?>(null) }

    fun startMonitoring() {
        if (ssid.isBlank()) {
            message = if (kk) "Алдымен үй Wi-Fi желісінің атауын сақтаңыз." else "Сначала сохраните имя домашней Wi-Fi сети."
            return
        }
        if (!isSystemLocationEnabled(context)) {
            message = if (kk) "Wi-Fi атауын анықтау үшін Android баптауларында геолокацияны қосыңыз." else "Для чтения имени Wi-Fi включите геолокацию в настройках Android."
            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            return
        }
        preferences.homeSsid = ssid
        context.startForegroundService(Intent(context, HomeControlService::class.java))
        message = if (kk) "Мониторинг іске қосылды." else "Мониторинг запущен."
    }

    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true || grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true) startMonitoring()
        else message = if (kk) "Wi-Fi атауын оқу үшін орналасу рұқсаты қажет." else "Для чтения имени Wi-Fi нужно разрешение геолокации."
    }

    Card(colors = CardDefaults.cardColors(containerColor = UiPanel), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("⌁", color = UiTeal, fontSize = 25.sp)
                Spacer(Modifier.size(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (kk) "Үйдегі Wi-Fi" else "Домашняя Wi-Fi", color = UiText, fontWeight = FontWeight.SemiBold)
                    Text(if (kk) "Желіге қосылу және ажыратылу триггері" else "Триггер подключения и отключения от сети", color = UiMuted, fontSize = 11.sp)
                }
                Box(Modifier.background((if (monitoring) UiTeal else UiGold).copy(alpha = .12f), RoundedCornerShape(50)).padding(horizontal = 9.dp, vertical = 5.dp)) {
                    Text(if (monitoring) if (kk) "ҚОСУЛЫ" else "ВКЛЮЧЕНО" else if (kk) "ӨШІРУЛІ" else "ВЫКЛЮЧЕНО", color = if (monitoring) UiTeal else UiGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
            val presenceLabel = when (presence.isHome) {
                true -> if (kk) "ҮЙДЕСІЗ" else "ВЫ ДОМА"
                false -> if (kk) "ҮЙДЕ ЕМЕССІЗ" else "НЕ ДОМА"
                null -> if (kk) "КҮЙІ БЕЛГІСІЗ" else "СОСТОЯНИЕ НЕИЗВЕСТНО"
            }
            Text(
                presenceLabel + if (monitoring) {
                    if (kk) " · Бақылау белсенді" else " · Мониторинг активен"
                } else {
                    if (kk) " · Соңғы белгілі күй" else " · Последнее известное состояние"
                },
                color = when (presence.isHome) { true -> UiTeal; false -> UiGold; null -> UiMuted },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedTextField(
                value = ssid,
                onValueChange = { ssid = it },
                enabled = !monitoring,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (kk) "Үй желісінің дәл атауы (SSID)" else "Точное имя домашней сети (SSID)") },
                supportingText = { Text(if (kk) "Үлкен/кіші әріптер маңызды. Құпиясөз сақталмайды." else "Регистр важен. Пароль Wi-Fi не сохраняется.") },
                singleLine = true
            )
            Button(
                onClick = {
                    if (ssid.isBlank()) message = if (kk) "SSID бос болмауы керек." else "SSID не может быть пустым."
                    else {
                        preferences.homeSsid = ssid
                        message = if (kk) "Үй желісі сақталды." else "Домашняя сеть сохранена."
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !monitoring,
                colors = ButtonDefaults.buttonColors(containerColor = UiRed)
            ) { Text(if (kk) "Желіні сақтау" else "Сохранить сеть") }
            if (monitoring) {
                OutlinedButton(
                    onClick = {
                        context.startService(Intent(context, HomeControlService::class.java).setAction(HomeControlService.ACTION_STOP))
                        message = if (kk) "Мониторинг тоқтатылды." else "Мониторинг остановлен."
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (kk) "Мониторингті тоқтату" else "Остановить мониторинг") }
            } else {
                Button(
                    onClick = {
                        if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                            context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                            startMonitoring()
                        } else {
                            locationPermission.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = UiTeal, contentColor = Color.Black)
                ) { Text(if (kk) "Қатысуды бақылауды қосу" else "Включить отслеживание присутствия") }
            }
            Text(
                if (kk) "Android Wi-Fi атауын оқу үшін орналасу рұқсатын және қосулы геолокация қызметін талап етеді. Жақын орналасуды таңдауға болады. Jarvis тек SSID оқиды, GPS координаттарын жинамайды. SSID сәйкестігі жеке тұлғаны растамайды." else "Android требует разрешение геолокации и включённую службу геолокации для чтения имени Wi-Fi. Можно выбрать приблизительное местоположение. Jarvis читает только SSID и не собирает GPS-координаты. Совпадение SSID не подтверждает личность пользователя.",
                color = UiMuted,
                fontSize = 11.sp
            )
            message?.let { Text(it, color = UiGold, fontSize = 12.sp) }
        }
    }
}

private fun isSystemLocationEnabled(context: Context): Boolean {
    val manager = context.getSystemService(LocationManager::class.java)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        manager.isLocationEnabled
    } else {
        Settings.Secure.getInt(context.contentResolver, Settings.Secure.LOCATION_MODE, Settings.Secure.LOCATION_MODE_OFF) != Settings.Secure.LOCATION_MODE_OFF
    }
}

private fun RuleExecutionResult.toUiMessage(kk: Boolean): String = when (this) {
    is RuleExecutionResult.Completed -> if (kk) "Расталды: $executedActions әрекет." else "Подтверждено: действий $executedActions."
    is RuleExecutionResult.Rejected -> if (kk) "Орындалмады: $reason" else "Не выполнено: $reason"
    is RuleExecutionResult.Failed -> if (kk) "Әрекет қатесі ${failedActionIndex + 1}: $reason" else "Ошибка действия ${failedActionIndex + 1}: $reason"
    RuleExecutionResult.TimedOut -> if (kk) "Құрылғыдан жауап күту уақыты аяқталды." else "Истекло время ожидания ответа устройства."
}
