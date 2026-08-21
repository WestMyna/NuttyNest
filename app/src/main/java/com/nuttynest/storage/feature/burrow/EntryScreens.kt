package com.nuttynest.storage.feature.burrow

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuttynest.storage.R
import com.nuttynest.storage.capability.StorageGrantMode
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.BottomActionArea
import com.nuttynest.storage.core.designsystem.component.BottomPrimaryAction
import com.nuttynest.storage.core.designsystem.component.NutButton
import com.nuttynest.storage.core.designsystem.component.NutButtonVariant
import com.nuttynest.storage.core.designsystem.component.pressClickable
import com.nuttynest.storage.core.designsystem.component.NutCardVariant
import com.nuttynest.storage.core.designsystem.component.NutEmpty
import com.nuttynest.storage.core.designsystem.component.NutListHeight
import com.nuttynest.storage.core.designsystem.component.NutListItem
import com.nuttynest.storage.core.designsystem.component.NutSnackbar
import com.nuttynest.storage.core.designsystem.component.NutSheet
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.component.SelectTopBar
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.feature.common.TransferProgressDialog
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.placeholder.NutIllus
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.domain.model.SecretItem
import com.nuttynest.storage.domain.model.TransferProgress
import com.nuttynest.storage.core.common.Formatters
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.formatSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SecretScreen(
    onBack: () -> Unit,
    variant: String? = null,
    viewModel: SecretViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val vault by viewModel.vault.collectAsStateWithLifecycle()
    val setupStep by viewModel.setupStep.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val transfer by viewModel.transfer.collectAsStateWithLifecycle()
    var selectionMode by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var detailItem by remember { mutableStateOf<SecretItem?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.endSecureExternalAction()
        viewModel.import(uris.map(android.net.Uri::toString))
    }
    val moveOutLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        viewModel.endSecureExternalAction()
        uri?.let { viewModel.moveOut(selected, it.toString()) }
    }
    val openImporter = {
        viewModel.beginSecureExternalAction()
        importLauncher.launch(arrayOf("*/*"))
    }

    val biometricTitle = stringResource(R.string.burrow_secret_biometric_title)
    val cancelText = stringResource(R.string.common_cancel)
    val launchBiometric: () -> Unit = {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || activity == null) {
            viewModel.biometricUnavailable()
        } else {
            val signal = CancellationSignal()
            val callback = object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    viewModel.biometricAuthenticated()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                    ) viewModel.biometricUnavailable()
                }
            }
            runCatching {
                BiometricPrompt.Builder(activity)
                    .setTitle(biometricTitle)
                    .setNegativeButton(cancelText, ContextCompat.getMainExecutor(activity)) { _, _ -> signal.cancel() }
                    .build()
                    .authenticate(signal, ContextCompat.getMainExecutor(activity), callback)
            }.onFailure { viewModel.biometricUnavailable() }
        }
    }

    DisposableEffect(activity, variant) {
        if (variant == null) activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            viewModel.lockNow()
            if (variant == null) activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onForegrounded() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onBackgrounded() }

    val showSetup = variant == null && !vault.configured
    val showUnlocked = variant == "unlocked" || (variant == null && vault.unlocked)
    LaunchedEffect(feedback) {
        if (feedback is SecretFeedback.MovedOut) {
            selected = emptySet()
            selectionMode = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        when {
            showSetup && setupStep == SecretSetupStep.INTRO -> SecretSetupIntro(onBack, viewModel::beginSetup)
            showSetup -> AppScaffold(insetTop = false) {
                SecretLock(
                    hint = when {
                        feedback is SecretFeedback.SetupMismatch -> stringResource(R.string.burrow_secret_setup_mismatch)
                        setupStep == SecretSetupStep.CONFIRM_PIN -> stringResource(R.string.burrow_secret_setup_confirm)
                        else -> stringResource(R.string.burrow_secret_setup_create)
                    },
                    wrong = feedback is SecretFeedback.SetupMismatch,
                    biometricEnabled = false,
                    onPin = viewModel::submitSetupPin,
                    onBiometric = null,
                )
            }
            showUnlocked -> AppScaffold(
                topBar = {
                    if (selectionMode) {
                        SelectTopBar(
                            count = selected.size,
                            allSelected = vault.items.isNotEmpty() && selected.size == vault.items.size,
                            onExit = { selectionMode = false; selected = emptySet() },
                            onSelectAll = {
                                selected = if (selected.size == vault.items.size) emptySet()
                                else vault.items.mapTo(linkedSetOf(), SecretItem::id)
                            },
                        )
                    } else {
                        TopBar(
                            title = stringResource(R.string.burrow_secret_title),
                            onBack = onBack,
                            actions = {
                                NutButton(
                                    onClick = openImporter,
                                    variant = NutButtonVariant.Text,
                                    label = stringResource(R.string.burrow_secret_move_in),
                                )
                            },
                        )
                    }
                },
                bottom = if (selectionMode && selected.isNotEmpty()) {{
                    BottomPrimaryAction(
                        onClick = {
                            viewModel.beginSecureExternalAction()
                            moveOutLauncher.launch(null)
                        },
                        label = stringResource(R.string.burrow_secret_move_out_count, selected.size.toString()),
                    )
                }} else null,
            ) {
                if (vault.items.isEmpty()) {
                    NutEmpty(
                        illus = "il_scene_secret",
                        title = stringResource(R.string.burrow_secret_empty_title),
                        desc = stringResource(R.string.burrow_secret_empty_desc),
                        action = { NutButton(onClick = openImporter, label = stringResource(R.string.burrow_secret_move_in)) },
                    )
                } else {
                    SecretItemGrid(
                        items = vault.items,
                        selectionMode = selectionMode,
                        selected = selected,
                        onOpen = { detailItem = it },
                        onToggle = { id -> selected = selected.toggleSecret(id) },
                        onLongPress = { id -> selectionMode = true; selected = selected + id },
                    )
                }
            }
            else -> AppScaffold(insetTop = false) {
                SecretLock(
                    hint = when (val current = feedback) {
                        is SecretFeedback.WrongPin -> stringResource(R.string.burrow_secret_wrong_remaining, current.remaining.toString())
                        is SecretFeedback.LockedOut -> stringResource(R.string.burrow_secret_locked_wait)
                        else -> stringResource(R.string.burrow_secret_hint)
                    },
                    wrong = feedback is SecretFeedback.WrongPin || feedback is SecretFeedback.LockedOut,
                    lockedUntilMillis = (feedback as? SecretFeedback.LockedOut)?.untilMillis
                        ?: vault.lockoutUntilMillis.takeIf { it > System.currentTimeMillis() },
                    biometricEnabled = variant == null && vault.configured,
                    onPin = viewModel::submitUnlockPin,
                    onBiometric = launchBiometric,
                )
            }
        }

        detailItem?.let { item ->
            NutSheet(
                title = item.displayName,
                onClose = { detailItem = null },
            ) {
                Text(
                    text = stringResource(
                        R.string.burrow_secret_item_summary,
                        formatSize(item.sizeBytes, currentLocale()),
                        item.mimeType ?: stringResource(R.string.burrow_secret_item_unknown_type),
                    ),
                    style = NuttyType.t2,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
                Text(
                    text = stringResource(
                        R.string.burrow_secret_item_added,
                        Formatters.date(item.addedAtMillis, currentLocale()),
                    ),
                    style = NuttyType.c1,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
                NutButton(
                    onClick = {
                        selected = setOf(item.id)
                        detailItem = null
                        viewModel.beginSecureExternalAction()
                        moveOutLauncher.launch(null)
                    },
                    block = true,
                    label = stringResource(R.string.burrow_secret_move_out_one),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }

        (transfer as? SecretTransferUiState.Running)?.let { running ->
            TransferProgressDialog(
                TransferProgress(
                    currentFileName = running.progress.currentName.ifBlank { stringResource(R.string.burrow_secret_title) },
                    processedItems = running.progress.completedItems,
                    totalItems = running.progress.totalItems,
                    copiedBytes = running.progress.processedBytes,
                    totalBytes = running.progress.totalBytes,
                ),
                onCancel = viewModel::cancelTransfer,
            )
        }

        when (val current = feedback) {
            SecretFeedback.BiometricUnavailable -> NutSnackbar(
                stringResource(R.string.burrow_secret_biometric_unavailable),
                onTimeout = viewModel::clearFeedback,
            )
            SecretFeedback.SetupFailed -> NutSnackbar(
                stringResource(R.string.snack_operation_failed),
                onTimeout = viewModel::clearFeedback,
            )
            is SecretFeedback.Imported -> NutSnackbar(
                stringResource(
                    if (current.result.originalsRetained > 0) R.string.burrow_secret_import_retained
                    else R.string.burrow_secret_import_success,
                    current.result.imported.toString(),
                    current.result.originalsRetained.toString(),
                ),
                onTimeout = viewModel::clearFeedback,
            )
            is SecretFeedback.MovedOut -> NutSnackbar(
                stringResource(R.string.burrow_secret_move_out_success, current.result.moved.toString()),
                onTimeout = viewModel::clearFeedback,
            )
            else -> Unit
        }
    }
}

@Composable
private fun SecretSetupIntro(onBack: () -> Unit, onContinue: () -> Unit) {
    AppScaffold(
        topBar = { TopBar(title = "", onBack = onBack) },
        bottom = {
            BottomPrimaryAction(
                onClick = onContinue,
                label = stringResource(R.string.burrow_secret_setup_action),
            )
        },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NutIllus("il_scene_secret", size = 200.dp)
            Text(stringResource(R.string.burrow_secret_setup_title), style = NuttyType.h1, textAlign = TextAlign.Center)
            Text(
                stringResource(R.string.burrow_secret_setup_desc),
                style = NuttyType.t2,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            NuttyCard(Modifier.fillMaxWidth().padding(top = 24.dp), variant = NutCardVariant.Plain) {
                Text(stringResource(R.string.burrow_secret_setup_warning), style = NuttyType.t2, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun SecretLock(
    hint: String,
    wrong: Boolean,
    lockedUntilMillis: Long? = null,
    biometricEnabled: Boolean,
    onPin: (String) -> Unit,
    onBiometric: (() -> Unit)?,
) {
    var entered by remember(hint) { mutableStateOf("") }
    var remainingSeconds by remember(lockedUntilMillis) {
        mutableIntStateOf(((lockedUntilMillis.orZero() - System.currentTimeMillis()).coerceAtLeast(0L) / 1000L).toInt())
    }
    val shake = remember { Animatable(0f) }
    val reducedMotion = NuttyTheme.motion.reduced
    LaunchedEffect(wrong) {
        if (wrong && !reducedMotion) {
            listOf(-8f, 8f, -8f, 8f, -8f, 0f).forEach { target ->
                shake.animateTo(target, tween(40))
            }
        }
        if (wrong) entered = ""
    }
    LaunchedEffect(lockedUntilMillis) {
        while (lockedUntilMillis != null && System.currentTimeMillis() < lockedUntilMillis) {
            remainingSeconds = ((lockedUntilMillis - System.currentTimeMillis() + 999L) / 1000L).toInt()
            delay(1_000L)
        }
        remainingSeconds = 0
    }
    val lockedOut = remainingSeconds > 0
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp).padding(top = statusBar + 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NutIllus("il_scene_secret", size = 200.dp)
        Text(stringResource(R.string.burrow_secret_title), style = NuttyType.h1)
        Text(
            if (lockedOut) stringResource(R.string.burrow_secret_locked_seconds, remainingSeconds.toString()) else hint,
            style = NuttyType.t2,
            color = if (wrong || lockedOut) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        Row(
            Modifier.padding(vertical = 24.dp).offset {
                IntOffset(shake.value.dp.roundToPx(), 0)
            },
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            repeat(6) { i ->
                val active = i < entered.length
                val dotColor = if (wrong || lockedOut) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                Box(
                    Modifier.size(12.dp)
                        .background(if (active) dotColor else MaterialTheme.colorScheme.surface, CircleShape)
                        .border(2.dp, if (active) dotColor else MaterialTheme.colorScheme.outline, CircleShape),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("fp", "0", "del"),
            ).forEach { row ->
                Row(
                    Modifier.fillMaxWidth().widthIn(max = 260.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    row.forEach { key ->
                        val keyEnabled = !lockedOut && (key != "fp" || (biometricEnabled && onBiometric != null))
                        Box(
                            Modifier
                                .size(68.dp)
                                .then(
                                    if (key == "fp" || key == "del") Modifier
                                    else Modifier.background(MaterialTheme.colorScheme.surface, CircleShape),
                                )
                                .clip(CircleShape)
                                .pressClickable(enabled = keyEnabled) {
                                    when (key) {
                                        "del" -> entered = entered.dropLast(1)
                                        "fp" -> onBiometric?.invoke()
                                        else -> if (entered.length < 6) {
                                            entered += key
                                            if (entered.length == 6) onPin(entered)
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            when (key) {
                                "fp" -> if (biometricEnabled) NutIcon("ic_check")
                                "del" -> NutIcon("ic_back")
                                else -> Text(key, style = NuttyType.h2)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecretItemGrid(
    items: List<SecretItem>,
    selectionMode: Boolean,
    selected: Set<String>,
    onOpen: (SecretItem) -> Unit,
    onToggle: (String) -> Unit,
    onLongPress: (String) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                row.forEach { item ->
                    val isSelected = item.id in selected
                    val interaction = remember(item.id) { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val cellScale by animateFloatAsState(
                        when {
                            pressed -> 0.98f
                            isSelected -> 0.96f
                            else -> 1f
                        },
                        NuttyTheme.motion.micro(),
                        label = "secret-cell-scale",
                    )
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).scale(cellScale)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .combinedClickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { if (selectionMode) onToggle(item.id) else onOpen(item) },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongPress(item.id)
                                },
                            )
                            .then(if (isSelected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary) else Modifier),
                    ) {
                        NutIcon(
                            name = item.mimeType.secretIcon(),
                            size = 36.dp,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.Center),
                        )
                        Text(
                            item.displayName,
                            style = NuttyType.c2,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = .88f))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f).aspectRatio(1f)) }
            }
        }
    }
}

private fun String?.secretIcon(): String = when {
    this?.startsWith("image/") == true -> "ic_cat_image"
    this?.startsWith("video/") == true -> "ic_cat_video"
    this?.startsWith("audio/") == true -> "ic_cat_audio"
    else -> "ic_cat_doc"
}

private fun Set<String>.toggleSecret(id: String): Set<String> = if (id in this) this - id else this + id
private fun Long?.orZero(): Long = this ?: 0L
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable fun PermissionScreen(
    onBack: () -> Unit,
    variant: String? = null,
    onboarding: Boolean = false,
    onOnboardingDone: () -> Unit = {},
    viewModel: PermissionViewModel = hiltViewModel(),
    onboardingViewModel: OnboardingViewModel = hiltViewModel(),
) {
    var expanded by remember { mutableStateOf(false) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val safMode = variant == "play" ||
        (variant == null && state.mode == StorageGrantMode.DIRECTORY_TREE)
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result -> viewModel.onGrantResult(result.data) }
    val runtimePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { viewModel.onRuntimePermissionResult() }
    val onboardingState by onboardingViewModel.uiState.collectAsStateWithLifecycle()
    val finishFlow: () -> Unit = if (onboarding) {
        onboardingViewModel::complete
    } else {
        onBack
    }
    val grantAction: () -> Unit = if (state.granted) {
        finishFlow
    } else {
        {
            val permissions = viewModel.requiredRuntimePermissions()
            if (permissions.isEmpty()) {
                launcher.launch(viewModel.createGrantIntent())
            } else {
                runtimePermissionLauncher.launch(permissions)
            }
        }
    }
    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(onboarding, onboardingState.completed) {
        if (onboarding && onboardingState.completed) onOnboardingDone()
    }
    AppScaffold(
        topBar = { TopBar(title = "", onBack = onBack, closeIcon = true) },
        bottom = {
            BottomActionArea(surface = false) {
                if (state.failed) {
                    Text(
                        stringResource(R.string.perm_grant_failed),
                        style = NuttyType.c1,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                NutButton(
                    grantAction,
                    block = true,
                    label = stringResource(if (state.granted) R.string.common_done else R.string.common_go_enable),
                )
                if (!state.granted) {
                    NutButton(
                        finishFlow,
                        block = true,
                        variant = NutButtonVariant.Text,
                        label = stringResource(R.string.common_not_now),
                    )
                }
            }
        },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            NutIllus("il_scene_permission", size = 200.dp, breathe = true)
            Text(if (state.granted) stringResource(R.string.perm_granted_title) else if (safMode) stringResource(R.string.perm_saf_title) else stringResource(R.string.perm_title), style = NuttyType.h1, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp))
            Text(if (state.granted) stringResource(R.string.perm_granted_desc) else if (safMode) stringResource(R.string.perm_saf_desc) else stringResource(R.string.perm_desc), style = NuttyType.t2, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp).widthIn(max = 260.dp))
            NuttyCard(Modifier.fillMaxWidth().padding(top = 24.dp), variant = NutCardVariant.Plain) {
                listOf(R.string.perm_promise_1, R.string.perm_promise_2, R.string.perm_promise_3).forEach { label ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NutIcon("ic_check", size = 18.dp, tint = ColorGreen)
                        Text(
                            stringResource(label),
                            style = NuttyType.t2,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            NutListItem(modifier = Modifier.padding(top = 8.dp), height = NutListHeight.Single, onClick = { expanded = !expanded }, showChevron = !expanded) { Text(stringResource(R.string.perm_why), style = NuttyType.t2) }
            if (expanded) Text(
                stringResource(R.string.perm_why_detail),
                style = NuttyType.c1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable fun OnboardScreen(
    onDone: () -> Unit,
    onRequestPermission: () -> Unit,
    forceVisible: Boolean = false,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val titles = listOf(R.string.onboard_1_title, R.string.onboard_2_title, R.string.onboard_3_title)
    val descs = listOf(R.string.onboard_1_desc, R.string.onboard_2_desc, R.string.onboard_3_desc)
    val pagerState = rememberPagerState(pageCount = titles::size)
    val scope = rememberCoroutineScope()
    val page = pagerState.currentPage
    val reducedMotion = NuttyTheme.motion.reduced
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LaunchedEffect(state.completed, forceVisible) {
        // 已完成引导的真机仍需能通过 Debug 截图入口复验 P-23。
        if (state.completed && !forceVisible) onDone()
    }
    AppScaffold(
        insetTop = false,
        scrolled = false,
        bottom = {
            BottomActionArea(surface = false) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    repeat(titles.size) { index ->
                        val indicatorWidth by animateDpAsState(
                            if (index == page) 20.dp else 8.dp,
                            NuttyTheme.motion.micro(),
                            label = "onboarding-indicator-width",
                        )
                        Box(
                            Modifier
                                .size(indicatorWidth, 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index == page) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                ),
                        )
                    }
                }
                if (state.saveFailed) {
                    Text(
                        stringResource(R.string.onboard_save_failed),
                        style = NuttyType.c1,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                NutButton(
                    onClick = {
                        if (page == titles.lastIndex) {
                            onRequestPermission()
                        } else {
                            scope.launch {
                                if (reducedMotion) pagerState.scrollToPage(page + 1)
                                else pagerState.animateScrollToPage(page + 1)
                            }
                        }
                    },
                    enabled = !state.completing,
                    block = true,
                    label = stringResource(
                        if (page == titles.lastIndex) R.string.onboard_permission_action else R.string.onboard_next,
                    ),
                )
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { index ->
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val compact = maxHeight < 580.dp || maxWidth < 340.dp ||
                        androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f
                    val illustrationSize = (if (compact) 220.dp else 280.dp)
                        .coerceAtMost(maxWidth - 48.dp)
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp)
                            .padding(
                                top = statusTop + if (compact) 32.dp else 68.dp,
                                bottom = 24.dp,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        NutIllus("il_onboard_${index + 1}", size = illustrationSize)
                        Text(
                            stringResource(titles[index]),
                            style = NuttyType.h1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = if (compact) 18.dp else 30.dp),
                        )
                        Text(
                            stringResource(descs[index]),
                            style = NuttyType.t2,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp).widthIn(max = 320.dp),
                        )
                    }
                }
            }
            Text(
                stringResource(R.string.onboard_skip),
                style = NuttyType.t2,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = statusTop + 8.dp, end = 12.dp)
                    .pressClickable(enabled = !state.completing, onClick = viewModel::complete)
                    .padding(12.dp),
            )
        }
    }
}

private val ColorGreen = androidx.compose.ui.graphics.Color(0xFF65A66B)
