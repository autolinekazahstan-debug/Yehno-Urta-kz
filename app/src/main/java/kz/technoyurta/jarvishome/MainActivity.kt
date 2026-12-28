package kz.technoyurta.jarvishome

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Graphite = Color(0xFF111318)
private val Panel = Color(0xFF1B2028)
private val NeonRed = Color(0xFFFF3B4E)
private val Muted = Color(0xFF9AA4B2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = NeonRed,
                background = Graphite,
                surface = Panel,
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                JarvisHomeScreen()
            }
        }
    }
}

@Composable
private fun JarvisHomeScreen() {
    var address by rememberSaveable { mutableStateOf("http://homeassistant.local:8123") }
    var validationMessage by remember { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Graphite
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Graphite)
                .padding(horizontal = 20.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = "ТЕХНОЮРТА",
                color = NeonRed,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp
            )
            Text(
                text = "Джарвис дома",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Один дом. Одна система. Один помощник.",
                color = Muted,
                fontSize = 14.sp
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("HOME ASSISTANT", fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(Modifier.weight(1f))
                        Text("НЕ ПОДКЛЮЧЁН", color = NeonRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Сначала укажем адрес домашнего сервера. Приложение пока не подключается и не отправляет команды.",
                        color = Muted,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = {
                            address = it
                            validationMessage = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Адрес Home Assistant") },
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            validationMessage = if (HomeAssistantAddressValidator.isValid(address)) {
                                "Формат адреса корректен. Сетевое подключение и безопасная авторизация будут следующим шагом."
                            } else {
                                "Проверь адрес: нужен http:// для локальной сети или https:// для защищённого внешнего адреса."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Проверить адрес")
                    }
                    validationMessage?.let {
                        Text(it, color = Muted, fontSize = 12.sp)
                    }
                }
            }

            Text("УСТРОЙСТВА", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Card(
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text("Пока нет подключённых устройств", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Здесь появятся реальные комнаты, датчики, свет, проектор и Алиса после подключения интеграций.",
                        color = Muted,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(Modifier.weight(1f))
            Text(
                "JARVIS HOME • MVP 0.1.0 • ЛОКАЛЬНАЯ СЕТЬ",
                color = Muted,
                fontSize = 10.sp,
                letterSpacing = 1.sp
            )
        }
    }
}
