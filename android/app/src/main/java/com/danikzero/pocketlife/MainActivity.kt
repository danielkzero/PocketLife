package com.danikzero.pocketlife

import android.os.Bundle
import android.os.Build
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.room.Room
import com.danikzero.pocketlife.data.PetRepository
import com.danikzero.pocketlife.data.ExplorationRepository
import com.danikzero.pocketlife.data.ExplorationNotifier
import com.danikzero.pocketlife.data.ManualExpeditionStatus
import com.danikzero.pocketlife.data.PocketLifeDatabase
import com.danikzero.pocketlife.engine.Pet
import com.danikzero.pocketlife.engine.PetActionResult
import com.danikzero.pocketlife.engine.LifeStage
import com.danikzero.pocketlife.engine.InvestigationProgress
import com.danikzero.pocketlife.engine.InvestigationStatus
import com.danikzero.pocketlife.engine.SearchFeedback
import com.danikzero.pocketlife.engine.PetStore
import com.danikzero.pocketlife.engine.PetNameGenerator
import com.danikzero.pocketlife.engine.SystemGameClock
import com.danikzero.pocketlife.overlay.PetOverlayService
import com.danikzero.pocketlife.sprites.SpriteLoader
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val database by lazy {
        Room.databaseBuilder(applicationContext, PocketLifeDatabase::class.java, "pocketlife.db")
            .addMigrations(
                PocketLifeDatabase.MIGRATION_1_2,
                PocketLifeDatabase.MIGRATION_2_3,
                PocketLifeDatabase.MIGRATION_3_4,
                PocketLifeDatabase.MIGRATION_4_5,
            )
            .build()
    }
    private val repository by lazy { PetRepository(database, SystemGameClock) }
    private val explorationRepository by lazy { ExplorationRepository(database, SystemGameClock) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PocketLifeScreen(repository, explorationRepository) }
    }
}

private enum class PetAnimation { IDLE, WALK, BLINK, SIT, JUMP, LIE, SLEEP, WAKE }

@androidx.compose.runtime.Composable
private fun PocketLifeScreen(repository: PetStore, explorationRepository: ExplorationRepository) {
    val scope = rememberCoroutineScope()
    var pet by remember { mutableStateOf<Pet?>(null) }
    var name by remember { mutableStateOf(PetNameGenerator.generate()) }
    var nameEdited by remember { mutableStateOf(false) }
    var hatching by remember { mutableStateOf(false) }
    var eggFrame by remember { mutableStateOf(0) }
    var isWalking by remember { mutableStateOf(false) }
    var jumping by remember { mutableStateOf(false) }
    var waking by remember { mutableStateOf(false) }
    var wasSleeping by remember { mutableStateOf(false) }
    var petEmotion by remember { mutableStateOf<String?>(null) }
    var messageId by remember { mutableStateOf<Int?>(null) }
    var overlayHelp by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val overlayPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (Settings.canDrawOverlays(context)) {
            PetOverlayService.start(
                context,
                pet?.stage == LifeStage.BABY,
                pet?.takeIf { it.stage == LifeStage.BABY }?.let(::petMoodEmotion),
                isWalking,
                pet?.let { it.stage == LifeStage.BABY && it.needs.energy == 0 } == true,
            )
        }
    }

    LaunchedEffect(petEmotion) {
        if (petEmotion != null) {
            delay(1_700)
            petEmotion = null
        }
    }
    LaunchedEffect(jumping) {
        if (jumping) {
            delay(JUMP_ANIMATION_DURATION_MS)
            jumping = false
        }
    }

    LaunchedEffect(pet?.id, pet?.stage, pet?.needs?.energy) {
        val isSleeping = pet?.let { it.stage == LifeStage.BABY && it.needs.energy == 0 } == true
        if (wasSleeping && !isSleeping) {
            waking = true
            PetOverlayService.setSleeping(context, false)
            delay(WAKE_ANIMATION_DURATION_MS)
            waking = false
        } else {
            PetOverlayService.setSleeping(context, isSleeping)
        }
        wasSleeping = isSleeping
    }

    LaunchedEffect(pet?.id, pet?.name, pet?.stage) {
        val current = pet
        if (current?.stage == LifeStage.BABY && !nameEdited) name = current.name
    }
    var lastOverlayMood by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(pet?.id, pet?.needs) {
        val mood = pet?.takeIf { it.stage == LifeStage.BABY }?.let(::petMoodEmotion)
        if (mood != null && mood != lastOverlayMood) PetOverlayService.showEmotion(context, mood)
        lastOverlayMood = mood
    }
    LaunchedEffect(pet?.id, pet?.stage, isWalking) {
        if (pet?.stage == LifeStage.BABY) PetOverlayService.setWalking(context, isWalking)
    }

    LaunchedEffect(repository) {
        pet = repository.loadOrCreate()
        repository.observePet().collect { pet = it }
    }
    LaunchedEffect(hatching) {
        if (hatching) {
            petEmotion = "05_surprise"
            PetOverlayService.playHatching(context)
            for (frame in 1..9) {
                eggFrame = frame
                delay(180)
            }
            val result = repository.hatch(name)
            messageId = resultMessage(result)
            if (result is PetActionResult.Success) {
                name = result.pet.name
                nameEdited = true
                petEmotion = "19_sparkles"
            }
            hatching = false
            eggFrame = 0
        }
    }
    LaunchedEffect(repository) {
        while (true) {
            delay(60_000)
            pet = repository.refresh()
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(stringResource(R.string.home_title), style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.home_subtitle), style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(24.dp))

                Button(onClick = {
                    if (Settings.canDrawOverlays(context)) {
                        PetOverlayService.start(
                            context,
                            pet?.stage == LifeStage.BABY,
                            pet?.takeIf { it.stage == LifeStage.BABY }?.let(::petMoodEmotion),
                            isWalking,
                            pet?.let { it.stage == LifeStage.BABY && it.needs.energy == 0 } == true,
                        )
                    }
                    else overlayHelp = true
                }) { Text(stringResource(R.string.overlay_start)) }
                TextButton(onClick = { PetOverlayService.stop(context) }) {
                    Text(stringResource(R.string.overlay_stop))
                }

                val currentPet = pet
                if (currentPet == null) {
                    Text(stringResource(R.string.loading_pet))
                } else if (currentPet.stage == LifeStage.EGG) {
                    Text(stringResource(R.string.egg_description), style = MaterialTheme.typography.titleMedium)
                    PetSprite(isEgg = true, birthFrame = eggFrame, emotionName = petEmotion)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(24); nameEdited = true },
                        label = { Text(stringResource(R.string.pet_name_label)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    TextButton(onClick = { name = PetNameGenerator.generate(); nameEdited = true }) {
                        Text(stringResource(R.string.regenerate_name_button))
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { hatching = true }, enabled = name.isNotBlank() && !hatching) {
                        Text(stringResource(R.string.hatch_button))
                    }
                } else {
                    PetSprite(
                        isEgg = false,
                        birthFrame = 0,
                        emotionName = petEmotion ?: petMoodEmotion(currentPet),
                        walking = isWalking,
                        jumping = jumping,
                        sleeping = currentPet.needs.energy == 0,
                        waking = waking,
                    )
                    Text(currentPet.name, style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(R.string.pet_description), style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(24); nameEdited = true },
                        label = { Text(stringResource(R.string.pet_name_label)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                val result = repository.rename(name)
                                messageId = resultMessage(result)
                                if (result is PetActionResult.Success) name = result.pet.name
                            }
                        },
                        enabled = name.isNotBlank() && name.trim() != currentPet.name,
                    ) { Text(stringResource(R.string.rename_button)) }
                    Spacer(Modifier.height(16.dp))
                    NeedRow(stringResource(R.string.need_satiety), currentPet.needs.satiety)
                    NeedRow(stringResource(R.string.need_energy), currentPet.needs.energy)
                    NeedRow(stringResource(R.string.need_happiness), currentPet.needs.happiness)
                    NeedRow(stringResource(R.string.need_hygiene), currentPet.needs.hygiene)
                    NeedRow(stringResource(R.string.need_health), currentPet.needs.health)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = {
                            scope.launch {
                                val result = repository.feed()
                                messageId = resultMessage(result)
                                if (result is PetActionResult.Success) {
                                    petEmotion = "20_hearts"
                                    PetOverlayService.showEmotion(context, "20_hearts")
                                }
                            }
                        }) {
                            Text(stringResource(R.string.feed_button))
                        }
                        Button(onClick = {
                            scope.launch {
                                val result = repository.play()
                                messageId = resultMessage(result)
                                if (result is PetActionResult.Success) {
                                    jumping = true
                                    petEmotion = "21_motion"
                                    PetOverlayService.showEmotion(context, "21_motion")
                                }
                            }
                        }) {
                            Text(stringResource(R.string.play_button))
                        }
                    }
                }
                currentPetOrNull(pet)?.let {
                    ExplorationPanel(it, explorationRepository) { isWalking = it }
                }
                Spacer(Modifier.height(12.dp))
                messageId?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium) }
            }
        }
        if (overlayHelp) {
            AlertDialog(
                onDismissRequest = { overlayHelp = false },
                title = { Text(stringResource(R.string.overlay_permission_title)) },
                text = { Text(stringResource(R.string.overlay_permission_body)) },
                confirmButton = {
                    TextButton(onClick = {
                        overlayHelp = false
                        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                        overlayPermissionLauncher.launch(intent)
                    }) { Text(stringResource(R.string.overlay_permission_open_settings)) }
                },
                dismissButton = {
                    TextButton(onClick = { overlayHelp = false }) { Text(stringResource(R.string.overlay_permission_later)) }
                },
            )
        }
    }
}

private fun currentPetOrNull(pet: Pet?): Pet? = pet

private fun petMoodEmotion(pet: Pet): String? = when {
    pet.needs.health <= 25 -> "17_nausea"
    pet.needs.happiness <= 25 -> "15_gloom"
    pet.needs.satiety <= 25 -> "03_exclamation"
    pet.needs.energy <= 25 -> "01_sleep"
    else -> null
}

@androidx.compose.runtime.Composable
private fun ExplorationPanel(
    pet: Pet,
    repository: ExplorationRepository,
    onWalkingChanged: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exploration by remember(pet.id) { mutableStateOf<com.danikzero.pocketlife.engine.ExplorationState?>(null) }
    var investigation by remember(pet.id) { mutableStateOf<InvestigationProgress?>(null) }
    var inventory by remember(pet.id) { mutableStateOf(emptyList<com.danikzero.pocketlife.data.InventoryEntity>()) }
    var manualStatus by remember(pet.id) { mutableStateOf<ManualExpeditionStatus?>(null) }
    var recognitionGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED)
    }
    var notificationPermissionGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var previousStepCount by remember(pet.id) { mutableStateOf<Long?>(null) }
    var walkingEvent by remember(pet.id) { mutableStateOf(0) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationPermissionGranted = it
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        recognitionGranted = it
    }
    val sensorManager = remember(context) { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val stepSensor = remember(sensorManager) { sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) }

    LaunchedEffect(pet.id) {
        exploration = repository.loadOrCreate(pet.id)
        investigation = repository.investigation(pet.id)
        inventory = repository.inventory(pet.id)
        manualStatus = repository.manualExpeditionStatus(pet.id)
        while (true) {
            delay(60_000)
            manualStatus = repository.manualExpeditionStatus(pet.id)
        }
    }
    DisposableEffect(pet.id, recognitionGranted) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val steps = event.values.firstOrNull()?.toLong() ?: return
                val previousSteps = previousStepCount
                previousStepCount = steps
                if (previousSteps != null && steps > previousSteps) {
                    onWalkingChanged(true)
                    val thisWalkingEvent = ++walkingEvent
                    scope.launch {
                        delay(WALKING_ANIMATION_HOLD_MS)
                        if (walkingEvent == thisWalkingEvent) onWalkingChanged(false)
                    }
                }
                val boot = android.provider.Settings.Global.getInt(context.contentResolver, android.provider.Settings.Global.BOOT_COUNT, 0)
                scope.launch {
                    val update = repository.recordSensorValue(pet.id, steps, boot)
                    exploration = update.state
                    ExplorationNotifier.notifyIfScreenIsOff(context, update)
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (recognitionGranted && stepSensor != null) sensorManager.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_NORMAL)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    Column(modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
        Text(stringResource(R.string.exploration_title), style = MaterialTheme.typography.titleLarge)
        if (!recognitionGranted) {
            Text(stringResource(R.string.exploration_permission_explanation))
            Button(onClick = { permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION) }) {
                Text(stringResource(R.string.exploration_enable_steps))
            }
        } else if (stepSensor == null) {
            Text(stringResource(R.string.exploration_sensor_unavailable))
        } else {
            Text(stringResource(R.string.exploration_steps_enabled))
            if (!notificationPermissionGranted) {
                Text(stringResource(R.string.exploration_notification_explanation))
                Button(onClick = {
                    ExplorationNotifier.prepare(context)
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }) { Text(stringResource(R.string.exploration_enable_notifications)) }
            }
        }
        if (pet.stage == LifeStage.BABY) {
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.manual_expedition_description))
            manualStatus?.let { status ->
                when {
                    status.hasActiveEncounter -> Text(stringResource(R.string.manual_expedition_active))
                    status.blockedByPhysicalDiscovery -> Text(stringResource(R.string.manual_expedition_finish_discovery))
                    status.canStart -> Button(onClick = {
                        scope.launch {
                            investigation = repository.startManualExpedition(pet.id)
                            manualStatus = repository.manualExpeditionStatus(pet.id)
                        }
                    }) { Text(stringResource(R.string.manual_expedition_start)) }
                    else -> Text(stringResource(R.string.manual_expedition_cooldown))
                }
            }
        }
        exploration?.let { state ->
            LinearProgressIndicator(progress = { (state.progress.toFloat() / state.target).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
            Text(when (state.status) {
                com.danikzero.pocketlife.engine.ExplorationStatus.WAITING -> stringResource(R.string.exploration_progress, state.progress)
                com.danikzero.pocketlife.engine.ExplorationStatus.CLUE -> stringResource(R.string.exploration_clue)
                com.danikzero.pocketlife.engine.ExplorationStatus.READY -> stringResource(R.string.exploration_ready)
            })
            if (state.status == com.danikzero.pocketlife.engine.ExplorationStatus.READY ||
                investigation?.status == InvestigationStatus.SEARCHING || investigation?.status == InvestigationStatus.SOLVED
            ) {
                investigation?.let { search ->
                    when (search.status) {
                        InvestigationStatus.READY -> {
                            Text(stringResource(R.string.investigation_description))
                            Button(onClick = {
                                scope.launch { investigation = repository.startInvestigation(pet.id) }
                            }) { Text(stringResource(R.string.investigation_start)) }
                        }
                        InvestigationStatus.SEARCHING -> {
                            search.feedback?.let { feedback ->
                                Text(stringResource(when (feedback) {
                                    SearchFeedback.COLD -> R.string.investigation_cold
                                    SearchFeedback.WARM -> R.string.investigation_warm
                                    SearchFeedback.HOT -> R.string.investigation_hot
                                    SearchFeedback.FOUND -> R.string.investigation_found
                                }))
                            }
                            val locations = androidx.compose.ui.res.stringArrayResource(R.array.investigation_locations)
                            locations.forEachIndexed { index, location ->
                                OutlinedButton(
                                    onClick = { scope.launch { investigation = repository.guessInvestigation(pet.id, index) } },
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text(location) }
                            }
                        }
                        InvestigationStatus.SOLVED -> {
                            Text(stringResource(R.string.investigation_found))
                            Button(onClick = {
                                scope.launch {
                                    if (repository.claimReady(pet.id)) {
                                        exploration = repository.loadOrCreate(pet.id)
                                        investigation = repository.investigation(pet.id)
                                        inventory = repository.inventory(pet.id)
                                        manualStatus = repository.manualExpeditionStatus(pet.id)
                                    }
                                }
                            }) { Text(stringResource(R.string.exploration_claim)) }
                        }
                        InvestigationStatus.CLAIMED -> Text(stringResource(R.string.investigation_found))
                    }
                }
            }
        }
        if (inventory.isNotEmpty()) {
            Text(stringResource(R.string.inventory_title), style = MaterialTheme.typography.titleMedium)
            inventory.forEach { item -> Text("${item.itemId}: ${item.quantity}") }
        }
    }
}

@androidx.compose.runtime.Composable
private fun PetSprite(
    isEgg: Boolean,
    birthFrame: Int,
    emotionName: String?,
    walking: Boolean = false,
    jumping: Boolean = false,
    sleeping: Boolean = false,
    waking: Boolean = false,
) {
    val context = LocalContext.current
    val frames = remember(context, isEgg) {
        if (isEgg) SpriteLoader.loadImageFrames(context, "nascimento", "birth")
        else SpriteLoader.loadImageFrames(context, "ocioso", "pet")
    }
    val walkingFrames = remember(context, isEgg) {
        if (isEgg) emptyList()
        else SpriteLoader.loadImageFrames(context, "caminhando", "walk", SpriteLoader.WALK_FRAME_COUNT)
    }
    val blinkFrames = remember(context, isEgg) {
        if (isEgg) emptyList()
        else SpriteLoader.loadImageFrames(context, "piscando", "blink", SpriteLoader.BLINK_FRAME_COUNT)
    }
    val jumpFrames = remember(context, isEgg) {
        if (isEgg) emptyList() else SpriteLoader.loadImageFrames(context, "pulando", "jump", SpriteLoader.JUMP_FRAME_COUNT)
    }
    val lieFrames = remember(context, isEgg) {
        if (isEgg) emptyList() else SpriteLoader.loadImageFrames(context, "deitando", "lie", SpriteLoader.LIE_FRAME_COUNT)
    }
    val sleepFrames = remember(context, isEgg) {
        if (isEgg) emptyList() else SpriteLoader.loadImageFrames(context, "deitando", "sleep", SpriteLoader.SLEEP_FRAME_COUNT)
    }
    val wakeFrames = remember(context, isEgg) {
        if (isEgg) emptyList() else SpriteLoader.loadImageFrames(context, "acordando", "wake", SpriteLoader.WAKE_FRAME_COUNT)
    }
    val sitFrames = remember(context, isEgg) {
        if (isEgg) emptyList() else SpriteLoader.loadImageFrames(context, "sentando", "sit", SpriteLoader.SIT_FRAME_COUNT)
    }
    var animation by remember(isEgg) { mutableStateOf(PetAnimation.IDLE) }
    var animationFrame by remember(isEgg) { mutableStateOf(0) }
    var idleFrame by remember(isEgg) { mutableStateOf(0) }

    LaunchedEffect(isEgg, walking, jumping, sleeping, waking) {
        if (isEgg) return@LaunchedEffect

        suspend fun play(mode: PetAnimation, sequence: List<androidx.compose.ui.graphics.ImageBitmap>, frameDelay: Long) {
            animation = mode
            for (index in sequence.indices) {
                animationFrame = index
                delay(frameDelay)
            }
        }

        if (jumping) play(PetAnimation.JUMP, jumpFrames, ACTION_FRAME_DELAY_MS)
        if (waking) play(PetAnimation.WAKE, wakeFrames, ACTION_FRAME_DELAY_MS)

        when {
            sleeping -> {
                play(PetAnimation.LIE, lieFrames, ACTION_FRAME_DELAY_MS)
                while (true) play(PetAnimation.SLEEP, sleepFrames, SLEEP_FRAME_DELAY_MS)
            }
            walking -> {
                while (true) play(PetAnimation.WALK, walkingFrames, WALKING_FRAME_DELAY_MS)
            }
            else -> {
                while (true) {
                    play(PetAnimation.IDLE, frames, IDLE_FRAME_DELAY_MS)
                    idleFrame = (idleFrame + 1) % frames.size
                    play(PetAnimation.BLINK, blinkFrames, BLINK_FRAME_DELAY_MS)
                    play(PetAnimation.IDLE, frames, IDLE_FRAME_DELAY_MS)
                    idleFrame = (idleFrame + 1) % frames.size
                    play(PetAnimation.SIT, sitFrames, SIT_FRAME_DELAY_MS)
                }
            }
        }
    }
    val sprite = when {
        isEgg -> frames[birthFrame.coerceIn(frames.indices)]
        else -> {
            val sequence = when (animation) {
                PetAnimation.IDLE -> frames
                PetAnimation.WALK -> walkingFrames
                PetAnimation.BLINK -> blinkFrames
                PetAnimation.SIT -> sitFrames
                PetAnimation.JUMP -> jumpFrames
                PetAnimation.LIE -> lieFrames
                PetAnimation.SLEEP -> sleepFrames
                PetAnimation.WAKE -> wakeFrames
            }
            sequence[animationFrame.coerceIn(sequence.indices)]
        }
    }
    val emotion = remember(context, emotionName) {
        emotionName?.let { SpriteLoader.loadImageBitmap(context, "onomatopeias/$it.png") }
    }
    Box(modifier = Modifier.size(220.dp), contentAlignment = Alignment.Center) {
        Image(
            bitmap = sprite,
            contentDescription = stringResource(
                when {
                    isEgg -> R.string.egg_sprite_description
                    sleeping -> R.string.pet_sleeping_description
                    walking -> R.string.pet_walking_description
                    jumping -> R.string.pet_playing_description
                    waking -> R.string.pet_waking_description
                    else -> R.string.pet_sprite_description
                },
            ),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        if (emotion != null) {
            Image(
                bitmap = emotion,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.align(Alignment.TopEnd).size(64.dp).offset(x = (-2).dp, y = 4.dp),
            )
        }
    }
}

@androidx.compose.runtime.Composable
private fun NeedRow(label: String, value: Int) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text("$label: $value/100")
        LinearProgressIndicator(progress = { value / 100f }, modifier = Modifier.fillMaxWidth())
    }
}

private fun resultMessage(result: PetActionResult): Int? = when (result) {
    is PetActionResult.Success -> null
    is PetActionResult.Rejected -> when (result.reason) {
        com.danikzero.pocketlife.engine.Rejection.STILL_EGG -> R.string.error_still_egg
        com.danikzero.pocketlife.engine.Rejection.ALREADY_NAMED -> R.string.error_already_named
        com.danikzero.pocketlife.engine.Rejection.NAME_REQUIRED -> R.string.error_name_required
        com.danikzero.pocketlife.engine.Rejection.NO_FOOD -> R.string.error_no_food
        com.danikzero.pocketlife.engine.Rejection.TOO_TIRED -> R.string.error_too_tired
    }
}

private const val WALKING_ANIMATION_HOLD_MS = 2_500L
private const val WALKING_FRAME_DELAY_MS = 140L
private const val BLINK_INTERVAL_MS = 5_500L
private const val BLINK_FRAME_DELAY_MS = 100L
private const val IDLE_FRAME_DELAY_MS = 180L
private const val SIT_FRAME_DELAY_MS = 170L
private const val ACTION_FRAME_DELAY_MS = 110L
private const val SLEEP_FRAME_DELAY_MS = 260L
private const val JUMP_ANIMATION_DURATION_MS = 1_200L
private const val WAKE_ANIMATION_DURATION_MS = 1_000L
