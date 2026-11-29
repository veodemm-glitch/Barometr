package com.example.barometer

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    BarometerScreen()
                }
            }
        }
    }
}

@Composable
fun BarometerScreen() {
    val context = LocalContext.current
    var pressureHpa by remember { mutableStateOf<Float?>(null) }
    var sensorAvailable by remember { mutableStateOf(true) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val pressureSensor = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE)

        if (pressureSensor == null) {
            sensorAvailable = false
            onDispose { }
        } else {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent?) {
                    event?.let {
                        pressureHpa = it.values[0]
                    }
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }

            sensorManager.registerListener(
                listener,
                pressureSensor,
                SensorManager.SENSOR_DELAY_UI
            )

            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "БАРОМЕТР",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            color = Color(0xFF90CAF9)
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (!sensorAvailable) {
            Text(
                text = "Датчик барометра не найден на этом устройстве.",
                color = MaterialTheme.colorScheme.error
            )
        } else if (pressureHpa == null) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(16.dp))
            Text("Ожидание данных с датчика...")
        } else {
            val hpa = pressureHpa!!
            val mmHg = hpa * 0.750062f
            val altitude = SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, hpa)

            BarometerDial(mmHg = mmHg)

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = String.format("%.1f мм рт. ст.", mmHg),
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = String.format("%.2f гПа (мбар)", hpa),
                fontSize = 18.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Барометрическая высота: ~${altitude.toInt()} м",
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Состояние: ${getWeatherHint(mmHg)}",
                        fontSize = 16.sp,
                        color = Color(0xFFA5D6A7)
                    )
                }
            }
        }
    }
}

@Composable
fun BarometerDial(mmHg: Float) {
    val minVal = 720f
    val maxVal = 790f
    val clamped = mmHg.coerceIn(minVal, maxVal)
    val fraction = (clamped - minVal) / (maxVal - minVal)
    val needleAngleDeg = 135f + fraction * 270f

    Canvas(modifier = Modifier.size(240.dp)) {
        val strokeWidth = 16.dp.toPx()
        val radius = (size.minDimension - strokeWidth) / 2
        val center = Offset(size.width / 2, size.height / 2)

        drawArc(
            color = Color.DarkGray,
            startAngle = 135f,
            sweepAngle = 270f,
            useCenter = false,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        drawArc(
            color = Color(0xFF42A5F5),
            startAngle = 135f,
            sweepAngle = fraction * 270f,
            useCenter = false,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        val angleRad = Math.toRadians(needleAngleDeg.toDouble())
        val needleLength = radius - 20.dp.toPx()
        val endX = center.x + (needleLength * cos(angleRad)).toFloat()
        val endY = center.y + (needleLength * sin(angleRad)).toFloat()

        drawLine(
            color = Color(0xFFFF7043),
            start = center,
            end = Offset(endX, endY),
            strokeWidth = 6.dp.toPx(),
            cap = StrokeCap.Round
        )

        drawCircle(
            color = Color.White,
            radius = 10.dp.toPx(),
            center = center
        )
    }
}

fun getWeatherHint(mmHg: Float): String {
    return when {
        mmHg < 745f -> "Низкое давление (возможны осадки, ветер)"
        mmHg in 745f..765f -> "Нормальное давление (переменная облачность)"
        else -> "Высокое давление (ясная, сухая погода)"
    }
}
