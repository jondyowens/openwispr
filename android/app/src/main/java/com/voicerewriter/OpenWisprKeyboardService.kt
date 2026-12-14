package com.voicerewriter

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.voicerewriter.ui.OpenWisprTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The voice keyboard: the keyboard area becomes one large mic button (tap to start and stop, or
 * hold to talk) and a thin row with settings, space, backspace and enter. There is deliberately
 * no letter layout; people switch to their normal keyboard to type.
 *
 * It runs the same pipeline as the floating bubble, through [DictationController], and delivers
 * with `commitText` on the field it is attached to. It never calls the accessibility service, and
 * it never starts an Activity to dictate: that would take window focus and detach the
 * InputConnection this whole class exists to hold. (The one exception is asking for the mic
 * permission, which a service cannot do. See [MicPermissionActivity]. The settings key opens the
 * app too, but that is the user leaving the keyboard, not a dictation.)
 */
class OpenWisprKeyboardService : InputMethodService(), LifecycleOwner, SavedStateRegistryOwner {

    // An InputMethodService is not a LifecycleOwner, but Compose needs one on the view tree.
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var controller: DictationController
    private lateinit var settingsRepo: SettingsRepository
    /** Settings of the take in flight, so stop() uses the same ones start() did. */
    private var takeSettings: Settings? = null
    /** Whether the take in flight started in an incognito field; fixed for the whole take. */
    private var takeIncognito = false
    /** A take is between the mic press and controller.start(), while settings load. */
    private var starting = false

    private var sensitive by mutableStateOf(false)
    private var incognito = false
    private var message by mutableStateOf<String?>(null)
    private var pressedAtMs = 0L
    private var stopOnRelease = false
    private var repeatJob: Job? = null

    /** This arrival through the voice subtype has been acted on; cleared when the input ends. */
    private var arrivalHandled = false
    /** The take in flight was started by another keyboard's mic key, so ending it returns there. */
    private var handoffTake = false

    override fun onCreate() {
        super.onCreate()
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        settingsRepo = SettingsRepository(applicationContext)
        controller = DictationController(applicationContext, scope).also { c ->
            c.onTake = { take -> deliver(take) }
        }
        // A failed hand-off take goes back too, like a delivered or cancelled one.
        scope.launch {
            controller.stage.collect {
                if (it != DictationController.Stage.ERROR) return@collect
                // A failed incognito take is not kept for retry: the error stays, the audio goes.
                if (!KeyboardField.keepsAudio(takeIncognito)) controller.discardPending()
                returnAfterHandoff()
            }
        }
    }

    override fun onCreateInputView(): android.view.View {
        // Compose finds its owners by walking up the view tree; an IME window has none of its own.
        window?.window?.decorView?.let {
            it.setViewTreeLifecycleOwner(this)
            it.setViewTreeSavedStateRegistryOwner(this)
        }
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@OpenWisprKeyboardService)
            setViewTreeSavedStateRegistryOwner(this@OpenWisprKeyboardService)
            setContent { OpenWisprTheme { Panel() } }
        }
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        sensitive = attribute != null && KeyboardField.isSensitive(attribute.inputType, attribute.imeOptions)
        incognito = attribute != null && KeyboardField.isIncognito(attribute.imeOptions)
        if (!restarting) message = null
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        // Back from the permission prompt: drop the "allow the microphone" note once it is granted.
        if (SetupUtils.micGranted(this)) message = null
        // Entered through the voice subtype (another keyboard's mic key): dictate right away.
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        if (KeyboardField.shouldAutoStart(imm.currentInputMethodSubtype?.mode, sensitive, arrivalHandled)) {
            arrivalHandled = true
            // A take still running (or starting) is left alone; beginTake refuses a second one.
            beginTake(handoff = true)
            // Android remembers the subtype we were entered with, so a later normal selection of
            // this keyboard would look like another hand-off. Put the normal subtype back now.
            resetToKeyboardSubtype(imm)
        }
    }

    private fun resetToKeyboardSubtype(imm: InputMethodManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val id = ComponentName(this, OpenWisprKeyboardService::class.java).flattenToShortString()
        val imi = imm.inputMethodList.firstOrNull { it.id == id } ?: return
        val keyboard = (0 until imi.subtypeCount).map { imi.getSubtypeAt(it) }
            .firstOrNull { !KeyboardField.VOICE_MODE.equals(it.mode, ignoreCase = true) } ?: return
        switchInputMethod(id, keyboard)
    }

    /**
     * The keyboard went away mid-take. Never leave the mic open behind a keyboard nobody can
     * see: finish the take, which saves the audio first and then delivers to the field if it is
     * still attached, or to the clipboard if not.
     */
    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        repeatJob?.cancel()
        if (finishingInput) arrivalHandled = false
        handoffTake = false // the keyboard is leaving anyway; do not switch again after the take
        if (controller.stage.value == DictationController.Stage.RECORDING) {
            takeSettings?.let { controller.stop(it) }
        }
    }

    override fun onDestroy() {
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        repeatJob?.cancel()
        controller.cancel(discardAudio = !KeyboardField.keepsAudio(takeIncognito))
        scope.cancel()
        super.onDestroy()
    }

    // ---------------- dictation ----------------

    private fun onMicDown() {
        pressedAtMs = System.currentTimeMillis()
        val stage = controller.stage.value
        when {
            stage == DictationController.Stage.RECORDING -> stopOnRelease = true // a tap on a live recording stops it
            KeyboardField.canBeginTake(stage, starting) -> beginTake()
            else -> Unit // starting or transcribing: wait for it
        }
    }

    private fun onMicUp() {
        val held = System.currentTimeMillis() - pressedAtMs
        val s = takeSettings
        if (controller.stage.value != DictationController.Stage.RECORDING || s == null) { stopOnRelease = false; return }
        // Held past the threshold means push-to-talk: letting go ends the take. A quick tap
        // leaves it recording until the next tap, like the bubble.
        if (stopOnRelease || held >= HOLD_MS) controller.stop(s)
        stopOnRelease = false
    }

    private fun beginTake(handoff: Boolean = false) {
        if (sensitive || !KeyboardField.canBeginTake(controller.stage.value, starting)) return
        if (!SetupUtils.micGranted(this)) {
            message = "Allow the microphone to dictate."
            startActivity(
                Intent(this, MicPermissionActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return
        }
        message = null
        // Decided by the field the take starts in, not whichever field it ends in.
        takeIncognito = incognito
        // Set before the launch: until start() runs the stage is still idle, and a second tap
        // in that window must not begin another take.
        starting = true
        scope.launch {
            try {
                val s = settingsRepo.settings.first()
                takeSettings = s
                handoffTake = handoff
                // No VAD: hold-to-talk needs the finger to decide, and a tap-started take is ended by
                // the next tap. The host package comes from the attached field, not window tracking.
                controller.start(s, currentInputEditorInfo?.packageName, holdToTalk = true)
            } finally {
                starting = false
            }
        }
    }

    private fun cancelTake() {
        controller.cancel(discardAudio = true)
        stopOnRelease = false
        returnAfterHandoff()
    }

    /** After a hand-off take ends, go back to the keyboard the user came from. */
    private fun returnAfterHandoff() {
        if (!KeyboardField.shouldReturnAfterTake(handoffTake, Build.VERSION.SDK_INT)) return
        handoffTake = false
        // Let the committed text reach the field before the input connection is torn down.
        scope.launch {
            delay(RETURN_DELAY_MS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) switchToPreviousInputMethod()
        }
    }

    /** Where a finished take goes: the attached field, else the clipboard. */
    private fun deliver(take: DictationController.Take) {
        val ic = currentInputConnection
        when (KeyboardField.deliveryTarget(ic != null)) {
            KeyboardField.Target.COMMIT -> {
                // One character of context, only to decide on a leading space. Not stored or logged.
                val lead = KeyboardField.leadingSpace(ic!!.getTextBeforeCursor(1, 0), take.text)
                ic.commitText(lead + take.text, 1)
                message = null
            }
            KeyboardField.Target.CLIPBOARD -> {
                val cb = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cb.setPrimaryClip(ClipData.newPlainText("dictation", take.text))
                message = "No field to type into. Copied to the clipboard."
            }
        }
        // Incognito fields asked not to be learned from: type the text, keep no history of it,
        // and delete the saved audio rather than settling it (settled audio stays on Home).
        if (KeyboardField.keepsAudio(takeIncognito)) {
            LastDictation.set(applicationContext, take.text)
            controller.record(take, take.text, edited = false)
            controller.settle(take, take.text)
        } else {
            controller.discardPending()
        }
        controller.cancel() // back to idle; the take is settled, so this keeps nothing
        returnAfterHandoff()
    }

    // ---------------- keys ----------------

    /**
     * Brings the OpenWispr app forward as the launcher would. Android shows its own keyboard
     * switcher while a keyboard is up, so this key opens the app instead of switching.
     */
    private fun openApp() {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Held settings key: the system picker, so a keyboard with no letters never strands anyone. */
    private fun showKeyboardPicker() {
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
    }

    /** Moves the cursor [n] characters (negative is left) with key events, so no field text is read. */
    private fun moveCursor(n: Int) {
        val key = if (n > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        repeat(kotlin.math.abs(n)) { sendDownUpKeyEvents(key) }
    }

    private fun backspaceOnce() {
        // A key event, not deleteSurroundingText: it deletes the selection when there is one.
        sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
    }

    private fun startBackspaceRepeat() {
        backspaceOnce()
        repeatJob?.cancel()
        repeatJob = scope.launch {
            delay(450)
            while (isActive) { backspaceOnce(); delay(60) }
        }
    }

    private fun stopBackspaceRepeat() { repeatJob?.cancel() }

    private fun enter() {
        val info = currentInputEditorInfo
        val action = info?.let { KeyboardField.enterAction(it.inputType, it.imeOptions) }
        if (action != null) currentInputConnection?.performEditorAction(action)
        else sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
    }

    // ---------------- UI ----------------

    @Composable
    private fun Panel() {
        val cs = MaterialTheme.colorScheme
        val stage by controller.stage.collectAsState()
        val error by controller.error.collectAsState()
        val notice by controller.notice.collectAsState()
        val recording = stage == DictationController.Stage.RECORDING
        val working = stage == DictationController.Stage.TRANSCRIBING ||
            stage == DictationController.Stage.CORRECTING ||
            stage == DictationController.Stage.WAITING_MODEL

        val status = when {
            sensitive -> "Voice is off in password fields"
            recording -> "Listening… tap or release to finish"
            stage == DictationController.Stage.WAITING_MODEL -> "Getting the speech model ready…"
            working -> "Writing it out…"
            error != null -> error
            message != null -> message
            notice != null -> notice
            else -> "Tap to talk, or hold"
        }

        Column(
            Modifier
                .fillMaxWidth()
                .background(cs.surface)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                status.orEmpty(),
                color = if (error != null && !recording) cs.error else cs.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().height(22.dp),
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (recording || working) {
                        SideKey(Icons.Default.Close, "Cancel") { cancelTake() }
                    }
                }
                MicButton(recording = recording, working = working, enabled = !sensitive)
                Box(Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SideKey(Icons.Default.Settings, "Open OpenWispr", onLongClick = ::showKeyboardPicker) { openApp() }
                SpaceBar(
                    Modifier.weight(1f),
                    onTap = { currentInputConnection?.commitText(" ", 1) },
                    onSteps = ::moveCursor,
                )
                HoldKey(Icons.AutoMirrored.Filled.Backspace, "Backspace", ::startBackspaceRepeat, ::stopBackspaceRepeat)
                SideKey(Icons.AutoMirrored.Filled.KeyboardReturn, "Enter") { enter() }
            }
        }
    }

    @Composable
    private fun MicButton(recording: Boolean, working: Boolean, enabled: Boolean) {
        val cs = MaterialTheme.colorScheme
        val down = rememberUpdatedState(::onMicDown)
        val up = rememberUpdatedState(::onMicUp)
        Box(
            Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(
                    when {
                        !enabled -> cs.outlineVariant
                        recording -> cs.error
                        else -> cs.primary
                    },
                )
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures(onPress = {
                        down.value()
                        tryAwaitRelease()
                        up.value()
                    })
                },
            contentAlignment = Alignment.Center,
        ) {
            when {
                working -> CircularProgressIndicator(Modifier.size(36.dp), color = cs.onPrimary, strokeWidth = 3.dp)
                recording -> Icon(Icons.Default.Stop, "Stop", tint = cs.onError, modifier = Modifier.size(40.dp))
                else -> Icon(Icons.Default.Mic, "Dictate", tint = cs.onPrimary, modifier = Modifier.size(40.dp))
            }
        }
    }

    @OptIn(ExperimentalFoundationApi::class) // combinedClickable, for the long press
    @Composable
    private fun SideKey(
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        label: String,
        onLongClick: (() -> Unit)? = null,
        onClick: () -> Unit,
    ) {
        val cs = MaterialTheme.colorScheme
        Box(
            Modifier
                .size(width = 64.dp, height = 44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(cs.surfaceVariant)
                .combinedClickable(onLongClick = onLongClick, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = cs.onSurface) }
    }

    /**
     * Tap inserts a space. Held past [SPACE_HOLD_MS] it becomes a cursor handle: a haptic tick,
     * then sliding left or right reports whole steps through [onSteps], and lifting inserts nothing.
     */
    @Composable
    private fun SpaceBar(modifier: Modifier, onTap: () -> Unit, onSteps: (Int) -> Unit) {
        val cs = MaterialTheme.colorScheme
        val haptic = LocalHapticFeedback.current
        val stepPx = with(LocalDensity.current) { CURSOR_STEP_DP.dp.toPx() }
        val tap = rememberUpdatedState(onTap)
        val steps = rememberUpdatedState(onSteps)
        Box(
            modifier
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(cs.surfaceVariant)
                .semantics(mergeDescendants = true) {
                    contentDescription = "Space"
                    onClick("Space") { tap.value(); true }
                }
                .pointerInput(stepPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var cancelled = false
                        val up = withTimeoutOrNull(SPACE_HOLD_MS) {
                            waitForUpOrCancellation().also { if (it == null) cancelled = true }
                        }
                        if (up != null) { tap.value(); return@awaitEachGesture }
                        if (cancelled) return@awaitEachGesture
                        // Still down after the hold delay: cursor mode until the finger lifts.
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        var drag = 0f
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            drag += change.position.x - change.previousPosition.x
                            val move = KeyboardField.cursorMove(drag, stepPx)
                            drag = move.remainder
                            if (move.steps != 0) steps.value(move.steps)
                            change.consume()
                        }
                    }
                },
        )
    }

    @Composable
    private fun HoldKey(
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        label: String,
        onDown: () -> Unit,
        onUp: () -> Unit,
    ) {
        val cs = MaterialTheme.colorScheme
        Box(
            Modifier
                .size(width = 64.dp, height = 44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(cs.surfaceVariant)
                .pointerInput(Unit) {
                    detectTapGestures(onPress = { onDown(); tryAwaitRelease(); onUp() })
                },
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = cs.onSurface) }
    }

    private companion object {
        /** Past this, a press is push-to-talk and releasing it ends the take. */
        const val HOLD_MS = 450L

        /** Pause between delivering a hand-off take and switching back, so the text lands first. */
        const val RETURN_DELAY_MS = 150L

        /** A press on the space bar still down after this is a cursor drag, not a space. */
        const val SPACE_HOLD_MS = 200L

        /** Horizontal travel per cursor step while dragging the space bar. */
        const val CURSOR_STEP_DP = 14
    }
}
