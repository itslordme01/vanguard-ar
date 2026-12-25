package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.CameraAimEngine
import com.example.core.GpsArenaTracker
import com.example.data.model.DroneSizeTier
import com.example.data.model.DroneTarget
import com.example.data.model.GameCatalog
import com.example.data.model.PracticeDifficulty
import com.example.data.model.UserProfile
import com.example.ui.components.FirstPersonWeaponOverlay
import com.example.ui.components.RadarBlip
import com.example.ui.components.TacticalRadar
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BlueTeam
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.GoldLegendary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnElectricBlue
import com.example.ui.theme.RedTeam
import com.example.ui.theme.TacticalWhite
import com.example.ui.viewmodel.MultiplayerUiState
import com.example.ui.viewmodel.OpponentArTarget
import com.example.ui.viewmodel.PracticeUiState
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen live CameraX AR gameplay view supporting both:
 * - Practice Mode (virtual flying drones, offline, no GPS needed)
 * - Multiplayer Mode (FFA / TDM, quantized GPS proximity radar, opponent AR targets)
 */
@Composable
fun ArGameplayScreen(
    isPractice: Boolean,
    profile: UserProfile,
    aimSensitivity: Float,
    useSimulatedArena: Boolean,
    practiceState: PracticeUiState,
    mpState: MultiplayerUiState,
    onFire: (yawDeg: Float, pitchDeg: Float) -> Unit,
    onReload: () -> Unit,
    onSwitchWeapon: () -> Unit,
    onPracticeDifficulty: (PracticeDifficulty) -> Unit,
    onTogglePracticeTimer: () -> Unit,
    onLocationUpdate: (relX: Double, relZ: Double, acc: Double) -> Unit,
    onExitMatch: () -> Unit
) {
    BackHandler { onExitMatch() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isPreview = LocalInspectionMode.current

    val aimEngine = remember { CameraAimEngine() }
    val aimState by aimEngine.state.collectAsStateWithLifecycle()

    val gpsTracker = remember(context) { GpsArenaTracker(context) }
    val gpsState by gpsTracker.state.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasCameraPermission = grants[Manifest.permission.CAMERA] == true || hasCameraPermission
        hasLocationPermission = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true || hasLocationPermission
    }

    LaunchedEffect(aimSensitivity) {
        aimEngine.setSensitivity(aimSensitivity)
    }

    LaunchedEffect(Unit) {
        val needed = buildList {
            if (!hasCameraPermission) add(Manifest.permission.CAMERA)
            if (!isPractice && !useSimulatedArena && !hasLocationPermission) {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    // Start / stop GPS tracker only for multiplayer when not simulated
    DisposableEffect(isPractice, useSimulatedArena, hasLocationPermission) {
        if (!isPractice) {
            gpsTracker.start(
                useSimulatedArena = useSimulatedArena,
                hasLocationPermission = hasLocationPermission,
                arenaRadiusMeters = mpState.room?.arenaRadiusMeters ?: 60
            )
        }
        onDispose { gpsTracker.stop() }
    }

    LaunchedEffect(gpsState.relX, gpsState.relZ, isPractice) {
        if (!isPractice) {
            onLocationUpdate(gpsState.relX, gpsState.relZ, gpsState.accuracyMeters)
        }
    }

    // Auto-finish when timed match hits zero
    val timeLeft = if (isPractice) practiceState.timeRemainingSeconds else mpState.timeRemainingSeconds
    val timerActive = if (isPractice) practiceState.timerEnabled else true
    LaunchedEffect(timeLeft, timerActive) {
        if (timerActive && timeLeft == 0) {
            onExitMatch()
        }
    }

    // Active weapon & skin
    val usingPrimary = if (isPractice) practiceState.usingPrimary else mpState.usingPrimary
    val weapon = GameCatalog.weaponById(if (usingPrimary) profile.primaryWeaponId else profile.secondaryWeaponId)
    val skin = GameCatalog.skinById(if (usingPrimary) profile.primarySkinId else profile.secondarySkinId)
    val ammo = if (isPractice) {
        if (practiceState.usingPrimary) practiceState.primaryAmmo else practiceState.secondaryAmmo
    } else {
        if (mpState.usingPrimary) mpState.primaryAmmo else mpState.secondaryAmmo
    }
    val isReloading = if (isPractice) practiceState.isReloading else mpState.isReloading
    val reloadProgress = if (isPractice) practiceState.reloadProgress else mpState.reloadProgress
    val muzzleFlash = if (isPractice) practiceState.muzzleFlashActive else mpState.muzzleFlashActive
    val recoil = if (isPractice) practiceState.recoilOffset else mpState.recoilOffset
    val hitMarker = if (isPractice) practiceState.hitMarkerActive else mpState.hitMarkerActive
    val hitElim = if (isPractice) practiceState.hitMarkerElim else mpState.hitMarkerElim
    val health = if (isPractice) 100 else mpState.health
    val score = if (isPractice) practiceState.score else mpState.score
    val bannerText = if (isPractice) practiceState.notification else mpState.feedBanner

    // Hold-to-fire support for automatic weapons
    var isHoldingFire by remember { mutableStateOf(false) }
    LaunchedEffect(isHoldingFire, weapon.id) {
        if (isHoldingFire) {
            onFire(aimState.yawDeg, aimState.pitchDeg)
            while (isHoldingFire && weapon.automatic) {
                delay(weapon.cooldownMs)
                onFire(aimState.yawDeg, aimState.pitchDeg)
            }
        }
    }

    // CameraX executor
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    // Build radar blips
    val radarBlips = remember(isPractice, practiceState.drones, mpState.targets) {
        if (isPractice) {
            practiceState.drones
                .filter { it.respawnCooldownMs <= 0L }
                .map { d ->
                    val rad = Math.toRadians(d.yawDeg.toDouble())
                    RadarBlip(
                        relX = (sin(rad) * d.distanceMeters).toFloat(),
                        relZ = (cos(rad) * d.distanceMeters).toFloat(),
                        isAlly = false
                    )
                }
        } else {
            mpState.targets.map { t ->
                val rad = Math.toRadians(t.yawDeg.toDouble())
                RadarBlip(
                    relX = (sin(rad) * t.distanceMeters).toFloat(),
                    relZ = (cos(rad) * t.distanceMeters).toFloat(),
                    isAlly = mpState.room?.mode == "TDM" && t.team == mpState.players.firstOrNull { it.uid == profile.userId }?.team
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    aimEngine.applyTouchAimDelta(drag.x, drag.y)
                }
            }
    ) {
        // 1. Live Rear Camera Feed (or tactical AR grid fallback when camera permission denied)
        if (hasCameraPermission && !isPreview) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        val providerFuture = ProcessCameraProvider.getInstance(ctx)
                        providerFuture.addListener({
                            try {
                                val provider = providerFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = surfaceProvider
                                }
                                val analysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                    .also { it.setAnalyzer(analysisExecutor, aimEngine) }
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    analysis
                                )
                            } catch (_: Exception) {
                                // Safe fallback if camera unavailable (emulator)
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Tactical night AR grid fallback when camera unavailable or denied
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    Brush.verticalGradient(listOf(Color(0xFF0A1118), Color(0xFF101B26), Color(0xFF070B10)))
                )
                val step = 72f
                val ox = (-aimState.yawDeg * 6f) % step
                val oy = (aimState.pitchDeg * 6f) % step
                var x = ox
                while (x < w) {
                    drawLine(ElectricBlue.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    x += step
                }
                var y = oy
                while (y < h) {
                    drawLine(ElectricBlue.copy(alpha = 0.08f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    y += step
                }
            }
        }

        // 2. AR Virtual Target Canvas (Flying Drones or Multiplayer Opponents)
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val fovX = 68f
            val fovY = 54f

            if (isPractice) {
                practiceState.drones.forEach { drone ->
                    if (drone.respawnCooldownMs > 0L) return@forEach
                    val dYaw = shortestAngleDelta(drone.yawDeg, aimState.yawDeg)
                    val dPitch = drone.pitchDeg - aimState.pitchDeg
                    if (kotlin.math.abs(dYaw) > fovX * 0.7f || kotlin.math.abs(dPitch) > fovY * 0.7f) return@forEach

                    val sx = cx + (dYaw / (fovX / 2f)) * (w * 0.48f)
                    val sy = cy - (dPitch / (fovY / 2f)) * (h * 0.42f)
                    val scale = (22f / drone.distanceMeters.coerceAtLeast(6f)).coerceIn(0.45f, 1.85f)
                    val radius = (drone.tier.radiusMeters * 30f * scale)
                    val flash = drone.hitFlashMs > 0L
                    drawArDrone(Offset(sx, sy), radius, drone, flash)
                }
                // Floating score/damage bursts
                practiceState.bursts.forEach { b ->
                    val frac = b.ageMs.toFloat() / b.maxAgeMs
                    val bx = cx + b.screenOffsetX * w
                    val by = cy + b.screenOffsetY * h - frac * 70f
                    drawCircle(
                        color = (if (b.isElim) GoldLegendary else ElectricBlue).copy(alpha = (1f - frac) * 0.45f),
                        radius = (if (b.isElim) 38f else 20f) * (0.6f + frac),
                        center = Offset(bx, by),
                        style = Stroke(width = 3f)
                    )
                }
            } else {
                mpState.targets.forEach { target ->
                    val dYaw = shortestAngleDelta(target.yawDeg, aimState.yawDeg)
                    val dPitch = target.pitchDeg - aimState.pitchDeg
                    if (kotlin.math.abs(dYaw) > fovX * 0.75f) return@forEach
                    val sx = cx + (dYaw / (fovX / 2f)) * (w * 0.48f)
                    val sy = cy - (dPitch / (fovY / 2f)) * (h * 0.36f)
                    val scale = (20f / target.distanceMeters.coerceAtLeast(6f)).coerceIn(0.5f, 1.7f)
                    val color = if (target.team == "BLUE") BlueTeam else RedTeam
                    drawArOpponent(Offset(sx, sy), 34f * scale, target, color)
                }
            }
        }

        // 3. Central Dynamic Crosshair & Hit Marker
        Canvas(
            modifier = Modifier
                .size(110.dp)
                .align(Alignment.Center)
        ) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val gap = 12f + recoil * 14f
            val len = 20f
            val col = when {
                hitElim -> GoldLegendary
                hitMarker -> CrimsonAlert
                else -> ElectricBlue
            }
            drawLine(col, Offset(c.x - gap - len, c.y), Offset(c.x - gap, c.y), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(col, Offset(c.x + gap, c.y), Offset(c.x + gap + len, c.y), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(col, Offset(c.x, c.y - gap - len), Offset(c.x, c.y - gap), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(col, Offset(c.x, c.y + gap), Offset(c.x, c.y + gap + len), strokeWidth = 3f, cap = StrokeCap.Round)
            drawCircle(TacticalWhite, radius = 3.5f, center = c)

            if (hitMarker) {
                val r1 = 10f
                val r2 = 24f
                for (signX in listOf(-1f, 1f)) {
                    for (signY in listOf(-1f, 1f)) {
                        drawLine(
                            color = col,
                            start = Offset(c.x + signX * r1, c.y + signY * r1),
                            end = Offset(c.x + signX * r2, c.y + signY * r2),
                            strokeWidth = 3.5f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        // 4. First-person Virtual Weapon Viewmodel
        FirstPersonWeaponOverlay(
            weapon = weapon,
            skin = skin,
            muzzleFlash = muzzleFlash,
            recoil = recoil,
            modifier = Modifier
                .size(width = 220.dp, height = 190.dp)
                .align(Alignment.BottomCenter)
        )

        // 5. Tactical HUD Overlay
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Left: Health + Tracking + GPS status
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = Color(0xBB0A1016),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp).width(142.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("HP", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                                Text("$health / 100", style = MaterialTheme.typography.labelSmall, color = TacticalWhite)
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (health / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = if (health > 35) EmeraldSafe else CrimsonAlert,
                                trackColor = Color(0xFF1F2B38)
                            )
                        }
                    }
                    Surface(
                        color = Color(0xAA0A1016),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = if (isPractice) EmeraldSafe else ElectricBlue, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                if (isPractice) "DRONE RANGE • ${aimState.statusLabel}" else gpsState.statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalWhite
                            )
                        }
                    }
                    // Practice Difficulty quick pills
                    if (isPractice) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            PracticeDifficulty.entries.forEach { diff ->
                                FilterChip(
                                    selected = practiceState.difficulty == diff,
                                    onClick = { onPracticeDifficulty(diff) },
                                    label = { Text(diff.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricBlue,
                                        selectedLabelColor = OnElectricBlue,
                                        containerColor = Color(0xAA0A1016),
                                        labelColor = TacticalWhite
                                    )
                                )
                            }
                        }
                    }
                }

                // Center: Match Timer + Score
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        color = Color(0xCC0A1016),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
                        modifier = Modifier.clickable { if (isPractice) onTogglePracticeTimer() }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                if (timerActive) {
                                    String.format("%02d:%02d", timeLeft / 60, timeLeft % 60)
                                } else "ENDLESS",
                                style = MaterialTheme.typography.titleLarge,
                                color = TacticalWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (isPractice) "SCORE $score • ${practiceState.dronesEliminated} KO" else "${mpState.room?.mode ?: "FFA"} • $score PTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricBlue
                            )
                        }
                    }
                    if (!bannerText.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = Color(0xCC0B1A24),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, GoldLegendary.copy(alpha = 0.6f))
                        ) {
                            Text(
                                bannerText,
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLegendary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Right: Radar + Exit + Calibrate
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { aimEngine.startCalibration() },
                            modifier = Modifier.testTag("calibrate_aim_button")
                        ) {
                            Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Calibrate camera aim", tint = ElectricBlue)
                        }
                        IconButton(
                            onClick = onExitMatch,
                            modifier = Modifier
                                .background(Color(0xBB2C1018), CircleShape)
                                .testTag("exit_match_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Exit match", tint = CrimsonAlert)
                        }
                    }
                    TacticalRadar(
                        blips = radarBlips,
                        aimYawDeg = aimState.yawDeg
                    )
                    if (isPractice) {
                        Text(
                            "${practiceState.accuracyPercent}% ACC",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSafe
                        )
                    } else {
                        Text(
                            "${mpState.players.size} PLAYERS",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue
                        )
                    }
                }
            }

            // Bottom HUD Row: Weapon/Ammo left | Fire + Reload right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Weapon Info + Switch
                Surface(
                    color = Color(0xCC0A1016),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, skin.accentColor.copy(alpha = 0.6f)),
                    modifier = Modifier.clickable(onClick = onSwitchWeapon).testTag("switch_weapon_button")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp).width(146.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(weapon.name.uppercase(), style = MaterialTheme.typography.labelMedium, color = TacticalWhite, maxLines = 1)
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "Switch weapon", tint = ElectricBlue, modifier = Modifier.size(16.dp))
                        }
                        Text(skin.name, style = MaterialTheme.typography.labelSmall, color = skin.accentColor)
                        Spacer(Modifier.height(4.dp))
                        if (isReloading) {
                            Text("RELOADING...", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                            LinearProgressIndicator(
                                progress = { reloadProgress },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                                color = AmberWarning,
                                trackColor = Color(0xFF1F2B38)
                            )
                        } else {
                            Text(
                                "$ammo / ${weapon.magazineSize}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (ammo <= 4) CrimsonAlert else ElectricBlue
                            )
                        }
                    }
                }

                // Fire & Reload controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = Color(0xCC0D141C),
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, ElectricBlue.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onReload)
                            .testTag("reload_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reload", tint = TacticalWhite, modifier = Modifier.size(26.dp))
                        }
                    }

                    // Oversized tactical Fire Trigger
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(listOf(ElectricBlue, Color(0xFF007A99)))
                            )
                            .border(3.dp, TacticalWhite.copy(alpha = 0.85f), CircleShape)
                            .pointerInput(weapon.id) {
                                detectTapGestures(
                                    onPress = {
                                        isHoldingFire = true
                                        tryAwaitRelease()
                                        isHoldingFire = false
                                    }
                                )
                            }
                            .testTag("fire_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("FIRE", style = MaterialTheme.typography.labelLarge, color = OnElectricBlue, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Calibration overlay
        if (aimState.isCalibrating) {
            Surface(
                color = Color(0xEE0A1118),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ElectricBlue),
                modifier = Modifier.align(Alignment.Center).padding(28.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("CALIBRATING CAMERA AIM", style = MaterialTheme.typography.titleLarge, color = ElectricBlue)
                    Spacer(Modifier.height(6.dp))
                    Text("Hold phone steady for 1 second...", style = MaterialTheme.typography.bodySmall, color = TacticalWhite)
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { aimState.calibrationProgress },
                        modifier = Modifier.width(180.dp).height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = ElectricBlue
                    )
                }
            }
        }

        // Safety Driving Pause Overlay
        if (!isPractice && gpsState.drivingWarning) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xE60A0D12)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("GAMEPLAY PAUSED", style = MaterialTheme.typography.displayMedium, color = CrimsonAlert)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "High travel speed detected (> 20 km/h). For your safety, do not play Vanguard AR while driving.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TacticalWhite,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = onExitMatch,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = TacticalWhite)
                    ) {
                        Text("EXIT MATCH")
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawArDrone(
    center: Offset,
    radius: Float,
    drone: DroneTarget,
    hitFlash: Boolean
) {
    val coreColor = when {
        hitFlash -> Color.White
        drone.tier == DroneSizeTier.HEAVY -> AmberWarning
        drone.tier == DroneSizeTier.SCOUT -> CrimsonAlert
        else -> ElectricBlue
    }
    // Rotor arms
    for (angle in listOf(45f, 135f, 225f, 315f)) {
        val rad = Math.toRadians(angle.toDouble())
        val rotor = Offset(
            center.x + (cos(rad) * radius * 1.15f).toFloat(),
            center.y + (sin(rad) * radius * 0.72f).toFloat()
        )
        drawLine(Color(0xFF394A5A), center, rotor, strokeWidth = radius * 0.14f)
        drawCircle(Color(0xCC111922), radius = radius * 0.34f, center = rotor)
        drawCircle(coreColor.copy(alpha = 0.75f), radius = radius * 0.34f, center = rotor, style = Stroke(width = 2.5f))
    }
    // Central armored chassis & glowing core ring
    drawCircle(Color(0xEE111922), radius = radius * 0.68f, center = center)
    drawCircle(coreColor, radius = radius * 0.56f, center = center, style = Stroke(width = 4f))
    drawCircle(if (hitFlash) Color.White else CrimsonAlert, radius = radius * 0.22f, center = center)

    // Floating HP bar
    val bw = radius * 1.7f
    val bh = 7f
    val hpFrac = (drone.hp.toFloat() / drone.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
    val barTopLeft = Offset(center.x - bw / 2f, center.y - radius * 1.15f)
    drawRoundRect(Color(0xAA0A1016), barTopLeft, Size(bw, bh), CornerRadius(4f, 4f))
    drawRoundRect(coreColor, barTopLeft, Size(bw * hpFrac, bh), CornerRadius(4f, 4f))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawArOpponent(
    center: Offset,
    sizeUnit: Float,
    target: OpponentArTarget,
    teamColor: Color
) {
    // Stylized holographic operator silhouette
    drawCircle(teamColor.copy(alpha = 0.2f), radius = sizeUnit * 1.45f, center = center)
    drawCircle(teamColor, radius = sizeUnit * 0.42f, center = Offset(center.x, center.y - sizeUnit * 0.85f), style = Stroke(3.5f))
    drawRoundRect(
        color = Color(0xBB0D141C),
        topLeft = Offset(center.x - sizeUnit * 0.55f, center.y - sizeUnit * 0.32f),
        size = Size(sizeUnit * 1.1f, sizeUnit * 1.45f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = teamColor,
        topLeft = Offset(center.x - sizeUnit * 0.55f, center.y - sizeUnit * 0.32f),
        size = Size(sizeUnit * 1.1f, sizeUnit * 1.45f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(3f)
    )
    // HP bar above opponent
    val bw = sizeUnit * 1.8f
    val hpFrac = (target.health / target.maxHealth.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val tl = Offset(center.x - bw / 2f, center.y - sizeUnit * 1.6f)
    drawRoundRect(Color(0xAA0A1016), tl, Size(bw, 8f), CornerRadius(4f, 4f))
    drawRoundRect(if (hpFrac > 0.35f) EmeraldSafe else CrimsonAlert, tl, Size(bw * hpFrac, 8f), CornerRadius(4f, 4f))
}

private fun shortestAngleDelta(target: Float, current: Float): Float {
    var diff = (target - current) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return diff
}
