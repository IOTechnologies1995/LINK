package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.TelecomManager
import androidx.core.content.IntentCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.telephony.CallController
import com.example.ui.CallLaunchRequest
import com.example.ui.LinkUiState
import com.example.ui.LinkViewModel
import com.example.ui.components.LinkHeaderBar
import com.example.ui.components.SatelliteTransmissionOverlay
import com.example.ui.components.SettingsAudioSheet
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.DialerScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.LinkTheme
import com.example.ui.theme.LocalLinkColors
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SilverGrey
import com.example.ui.theme.VoidBlack

private object LinkRoutes {
    const val DIALER = "dialer"
    const val CONTACTS = "contacts"
    const val HISTORY = "history"
}

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String,
)

private val LinkDestinations = listOf(
    NavDestinationItem(LinkRoutes.DIALER, R.string.nav_dialer, Icons.Rounded.Dialpad, "nav_dialer"),
    NavDestinationItem(LinkRoutes.CONTACTS, R.string.nav_contacts, Icons.Rounded.Contacts, "nav_contacts"),
    NavDestinationItem(LinkRoutes.HISTORY, R.string.nav_history, Icons.Rounded.History, "nav_history"),
)

class MainActivity : ComponentActivity() {
    private val linkViewModel: LinkViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        handleIncomingDialIntent(intent)
        setContent {
            val uiState by linkViewModel.uiState.collectAsStateWithLifecycle()
            LinkTheme(accentArgb = uiState.settings.activeAccentArgb) {
                LinkAppRoot(viewModel = linkViewModel, uiState = uiState)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingDialIntent(intent)
    }

    private fun handleIncomingDialIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "tel") {
            val number = data.schemeSpecificPart.orEmpty()
            if (number.isNotBlank()) {
                linkViewModel.onExternalDialNumber(number)
            }
        }
    }
}

@Composable
fun LinkAppRoot(
    viewModel: LinkViewModel,
    uiState: LinkUiState,
) {
    val isProximityNear by CallController.isProximityNear.collectAsStateWithLifecycle()
    val linkColors = LocalLinkColors.current
    val context = LocalContext.current
    val navController = rememberNavController()

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshPermissionsAndData()
    }

    val callLogPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.refreshPermissionsAndData()
    }

    val phonePermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.refreshPermissionsAndData()
    }

    val defaultDialerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshPermissionsAndData()
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri = result.data?.let { intent ->
                IntentCompat.getParcelableExtra(
                    intent,
                    RingtoneManager.EXTRA_RINGTONE_PICKED_URI,
                    Uri::class.java,
                )
            }
            if (pickedUri != null) {
                val title = runCatching {
                    RingtoneManager.getRingtone(context, pickedUri)?.getTitle(context)
                }.getOrNull()
                viewModel.setSystemRingtone(pickedUri.toString(), title)
            }
        }
    }

    val launchRingtonePicker: () -> Unit = {
        val currentUri = uiState.settings.systemRingtoneUri
            ?.let { runCatching { Uri.parse(it) }.getOrNull() }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Incoming Ringtone")
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentUri)
        }
        runCatching { ringtonePickerLauncher.launch(pickerIntent) }
    }

    val launchDefaultDialerPrompt: () -> Unit = {
        viewModel.createDefaultDialerIntent()?.let { intent ->
            runCatching { defaultDialerLauncher.launch(intent) }
        }
    }

    val requestFullPhonePermissions: () -> Unit = {
        val perms = buildList {
            add(Manifest.permission.CALL_PHONE)
            add(Manifest.permission.READ_PHONE_STATE)
            add(Manifest.permission.READ_CALL_LOG)
            add(Manifest.permission.WRITE_CALL_LOG)
            add(Manifest.permission.READ_CONTACTS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                add(Manifest.permission.ANSWER_PHONE_CALLS)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        phonePermissionsLauncher.launch(perms.toTypedArray())
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissionsAndData()
    }

    LaunchedEffect(Unit) {
        viewModel.callLaunchEvents.collect { request ->
            when (request) {
                is CallLaunchRequest.DirectPlaceCall -> {
                    placeCellularCallDirectly(context, request.phoneNumber)
                }
                is CallLaunchRequest.SystemDialerFallback -> {
                    val dialIntent = Intent(
                        Intent.ACTION_DIAL,
                        Uri.parse("tel:${Uri.encode(request.phoneNumber)}"),
                    )
                    runCatching { context.startActivity(dialIntent) }
                }
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val navigateToTab: (String) -> Unit = { route ->
        viewModel.playUiClick()
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        linkColors.backgroundTopTint,
                        VoidBlack,
                        VoidBlack,
                    )
                )
            ),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!useNavigationRail) {
                        Column(
                            modifier = Modifier
                                .background(ObsidianSurface.copy(alpha = 0.96f))
                                .windowInsetsPadding(WindowInsets.navigationBars),
                        ) {
                            HorizontalDivider(color = GraphiteBorder, thickness = 1.dp)
                            NavigationBar(
                                containerColor = Color.Transparent,
                                tonalElevation = 0.dp,
                            ) {
                                LinkDestinations.forEach { dest ->
                                    val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(dest.route) },
                                        modifier = Modifier.testTag(dest.testTag),
                                        icon = {
                                            Icon(
                                                imageVector = dest.icon,
                                                contentDescription = stringResource(dest.labelRes),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = linkColors.accent,
                                            selectedTextColor = linkColors.accent,
                                            indicatorColor = linkColors.accentContainer,
                                            unselectedIconColor = SilverGrey,
                                            unselectedTextColor = SilverGrey,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .windowInsetsPadding(WindowInsets.statusBars),
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = ObsidianSurface.copy(alpha = 0.92f),
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.navigationBars),
                        ) {
                            Spacer(modifier = Modifier.weight(1f))
                            LinkDestinations.forEach { dest ->
                                val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest.route) },
                                    modifier = Modifier.testTag(dest.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = dest.icon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = linkColors.accent,
                                        selectedTextColor = linkColors.accent,
                                        indicatorColor = linkColors.accentContainer,
                                        unselectedIconColor = SilverGrey,
                                        unselectedTextColor = SilverGrey,
                                    ),
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        LinkHeaderBar(
                            carrierStatus = uiState.carrierStatus,
                            isDefaultDialer = uiState.isDefaultDialer,
                            onRequestDefaultDialer = launchDefaultDialerPrompt,
                            onOpenSettings = { viewModel.setSettingsSheetOpen(true) },
                        )

                        NavHost(
                            navController = navController,
                            startDestination = LinkRoutes.DIALER,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        ) {
                            composable(LinkRoutes.DIALER) {
                                DialerScreen(
                                    dialedNumber = uiState.dialedNumber,
                                    matchedContact = uiState.matchedContact,
                                    onKeyPress = viewModel::onDialKeyPressed,
                                    onLongPressZero = viewModel::onLongPressZero,
                                    onBackspace = viewModel::onBackspace,
                                    onClear = viewModel::onClearNumber,
                                    onPasteNumber = viewModel::onPasteNumber,
                                    onCall = { viewModel.initiateCall(uiState.dialedNumber) },
                                )
                            }

                            composable(LinkRoutes.CONTACTS) {
                                ContactsScreen(
                                    contacts = uiState.contacts,
                                    pinnedContacts = uiState.pinnedContacts,
                                    searchQuery = uiState.contactsSearchQuery,
                                    hasContactsPermission = uiState.hasContactsPermission,
                                    isLoading = uiState.isLoadingContacts,
                                    onSearchQueryChange = viewModel::onSearchQueryChanged,
                                    onRequestContactsPermission = {
                                        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                    },
                                    onTogglePin = viewModel::togglePinContact,
                                    onCallContact = { contact ->
                                        viewModel.initiateCall(contact.phoneNumber, contact.name)
                                    },
                                )
                            }

                            composable(LinkRoutes.HISTORY) {
                                HistoryScreen(
                                    items = uiState.historyItems,
                                    selectedFilter = uiState.historyFilter,
                                    hasCallLogPermission = uiState.hasCallLogPermission,
                                    onRequestCallLogPermission = {
                                        callLogPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.READ_CALL_LOG,
                                                Manifest.permission.WRITE_CALL_LOG,
                                            )
                                        )
                                    },
                                    onFilterSelected = viewModel::onHistoryFilterChanged,
                                    onRedial = { item ->
                                        viewModel.initiateCall(item.phoneNumber, item.contactName)
                                    },
                                    onDeleteItem = viewModel::deleteHistoryItem,
                                    onClearAll = viewModel::clearAllHistory,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uiState.isSettingsSheetOpen) {
            SettingsAudioSheet(
                settings = uiState.settings,
                previewingRingtone = uiState.previewingRingtone,
                isDefaultDialer = uiState.isDefaultDialer,
                hasAllPhonePermissions = uiState.hasPhoneStatePermission &&
                    uiState.hasCallPhonePermission &&
                    uiState.hasCallLogPermission,
                onDismiss = { viewModel.setSettingsSheetOpen(false) },
                onToggleSound = viewModel::setSoundEffectsEnabled,
                onToggleHaptics = viewModel::setHapticFeedbackEnabled,
                onToggleAutoHandoff = viewModel::setAutoHandoffToDialer,
                onSelectSoundProfile = viewModel::setSoundProfile,
                onSelectRingtone = viewModel::setRingtonePreset,
                onTogglePreviewRingtone = viewModel::toggleRingtonePreview,
                onPickSystemRingtone = launchRingtonePicker,
                onSelectOutgoingAnimation = viewModel::setOutgoingAnimation,
                onSelectIncomingAnimation = viewModel::setIncomingAnimation,
                onSelectColorTheme = viewModel::setInterfaceColorTheme,
                onCustomAccentChange = viewModel::setCustomAccentArgb,
                onRequestDefaultDialer = launchDefaultDialerPrompt,
                onRequestPhonePermissions = requestFullPhonePermissions,
                onPreviewOutgoingSatellite = viewModel::previewOutgoingSatellite,
                onPreviewIncomingSatellite = viewModel::previewIncomingSatellite,
            )
        }

        uiState.transmissionState?.let { txState ->
            SatelliteTransmissionOverlay(
                state = txState,
                outgoingAnimation = uiState.settings.outgoingAnimation,
                incomingAnimation = uiState.settings.incomingAnimation,
                isProximityNear = isProximityNear,
                onHandoffNow = viewModel::handoffToDialerNow,
                onAnswer = viewModel::answerLiveCall,
                onRejectOrHangup = viewModel::rejectOrEndLiveCall,
                onToggleMute = viewModel::toggleMute,
                onToggleSpeaker = viewModel::toggleSpeaker,
                onDtmfDigit = viewModel::sendInCallDtmf,
                onDismiss = viewModel::dismissTransmissionOverlay,
            )
        }
    }
}

@SuppressLint("MissingPermission")
private fun placeCellularCallDirectly(context: Context, phoneNumber: String) {
    val uri = Uri.fromParts("tel", phoneNumber, null)
    val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
    val placedViaTelecom = runCatching {
        if (telecomManager != null) {
            telecomManager.placeCall(uri, Bundle())
            true
        } else {
            false
        }
    }.getOrDefault(false)

    if (!placedViaTelecom) {
        val callIntent = Intent(Intent.ACTION_CALL, Uri.parse("tel:${Uri.encode(phoneNumber)}"))
        runCatching { context.startActivity(callIntent) }
    }
}
