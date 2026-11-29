package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiBookRepository
import com.example.data.BiblioDesignTheme
import com.example.data.Book
import com.example.data.LibraryRepository
import com.example.data.ThemePreferences
import com.example.data.UiState
import com.example.data.authStateFlow
import com.example.data.configureAppCheck
import com.example.data.signOutUser
import com.example.ui.components.BiblioCanvasBackground
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BarcodeScannerScreen
import com.example.ui.screens.BookDetailScreen
import com.example.ui.screens.BookEditorScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ThemesProfileScreen
import com.example.ui.theme.BiblioFileTheme
import com.example.ui.theme.LocalBiblioThemeSpec
import com.example.viewmodel.DiscoverViewModel
import com.example.viewmodel.LibraryViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            BiblioFileRoot()
        }
    }
}

private enum class MainTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    LIBRARY(R.string.nav_library, Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "tab_library"),
    DISCOVER(R.string.nav_discover, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "tab_discover"),
    THEMES(R.string.nav_themes, Icons.Filled.Palette, Icons.Outlined.Palette, "tab_themes")
}

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data class Detail(val bookId: String) : OverlayRoute
    data class Editor(val editingBookId: String?, val prefilledDraft: Book? = null) : OverlayRoute
    data class Scanner(val returnToEditorBookId: String?) : OverlayRoute
}

@Composable
private fun BiblioFileRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themePrefs = remember(context) { ThemePreferences(context.applicationContext) }
    val selectedTheme by themePrefs.selectedTheme.collectAsStateWithLifecycle(initialValue = BiblioDesignTheme.CYBER)

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    BiblioFileTheme(designTheme = selectedTheme) {
        val user = currentUser
        if (user == null) {
            // Unauthenticated: render sign-in gate only (no Firestore ViewModels/listeners instantiated)
            AuthScreen(
                selectedTheme = selectedTheme,
                onSelectTheme = { theme ->
                    scope.launch { themePrefs.saveTheme(theme) }
                },
                onAuthSuccess = { /* authStateFlow updates automatically */ }
            )
        } else {
            val uid = user.uid
            // Key by uid so signing out or switching accounts tears down and recreates ViewModels cleanly
            key(uid) {
                AuthenticatedBiblioShell(
                    currentUserId = uid,
                    userName = user.displayName.orEmpty(),
                    userEmail = user.email.orEmpty(),
                    selectedTheme = selectedTheme
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedBiblioShell(
    currentUserId: String,
    userName: String,
    userEmail: String,
    selectedTheme: BiblioDesignTheme
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val libraryViewModel: LibraryViewModel = viewModel(
        key = "library_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LibraryViewModel(
                    repository = LibraryRepository(db),
                    aiRepository = AiBookRepository(),
                    themePreferences = ThemePreferences(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val discoverViewModel: DiscoverViewModel = viewModel(
        key = "discover_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                DiscoverViewModel(
                    aiRepository = AiBookRepository(),
                    libraryRepository = LibraryRepository(db)
                )
            }
        }
    )

    LaunchedEffect(currentUserId) {
        libraryViewModel.ensureProfileSynced(selectedTheme)
    }

    val allBooksState by libraryViewModel.booksState.collectAsStateWithLifecycle()
    val filteredBooksState by libraryViewModel.filteredBooksState.collectAsStateWithLifecycle()
    val filterState by libraryViewModel.filterState.collectAsStateWithLifecycle()
    val libraryMessage by libraryViewModel.statusMessage.collectAsStateWithLifecycle()
    val isCheckingAdaptation by libraryViewModel.adaptationLookupLoading.collectAsStateWithLifecycle()
    val isLookingUpBarcode by libraryViewModel.barcodeLookupLoading.collectAsStateWithLifecycle()
    val barcodeLookupError by libraryViewModel.barcodeLookupError.collectAsStateWithLifecycle()

    val recommendationsState by discoverViewModel.recommendationsState.collectAsStateWithLifecycle()
    val moodPrompt by discoverViewModel.moodPrompt.collectAsStateWithLifecycle()
    val addedTitles by discoverViewModel.addedTitles.collectAsStateWithLifecycle()
    val discoverMessage by discoverViewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(libraryMessage) {
        val msg = libraryMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            libraryViewModel.clearStatusMessage()
        }
    }
    LaunchedEffect(discoverMessage) {
        val msg = discoverMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            discoverViewModel.clearFeedback()
        }
    }

    var activeTab by rememberSaveable { mutableStateOf(MainTab.LIBRARY) }
    var overlayRoute by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }

    val allBooks: List<Book> = (allBooksState as? UiState.Success)?.data.orEmpty()
    val spec = LocalBiblioThemeSpec.current

    BiblioCanvasBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail && overlayRoute == OverlayRoute.None) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        if (overlayRoute == OverlayRoute.None) {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = when (activeTab) {
                                            MainTab.LIBRARY -> stringResource(R.string.app_name)
                                            MainTab.DISCOVER -> stringResource(R.string.discover_title)
                                            MainTab.THEMES -> stringResource(R.string.themes_title)
                                        },
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                },
                                actions = {
                                    if (activeTab == MainTab.LIBRARY) {
                                        IconButton(
                                            onClick = {
                                                libraryViewModel.clearBarcodeLookupError()
                                                overlayRoute = OverlayRoute.Scanner(returnToEditorBookId = null)
                                            },
                                            modifier = Modifier.testTag("top_bar_scan_upc_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.QrCodeScanner,
                                                contentDescription = stringResource(R.string.scanner_title),
                                                tint = spec.cyanAccent
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            val themes = BiblioDesignTheme.entries
                                            val next = themes[(themes.indexOf(selectedTheme) + 1) % themes.size]
                                            libraryViewModel.selectTheme(next)
                                        },
                                        modifier = Modifier.testTag("quick_cycle_theme_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Palette,
                                            contentDescription = "Cycle UI design scheme (Current: ${selectedTheme.displayName})",
                                            tint = spec.cyanAccent
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                                    titleContentColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    },
                    floatingActionButton = {
                        if (overlayRoute == OverlayRoute.None && activeTab == MainTab.LIBRARY) {
                            FloatingActionButton(
                                onClick = { overlayRoute = OverlayRoute.Editor(editingBookId = null) },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                shape = RoundedCornerShape(spec.buttonCornerRadius),
                                modifier = Modifier.testTag("fab_add_book")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = stringResource(R.string.library_add_book)
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail && overlayRoute == OverlayRoute.None) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                modifier = Modifier.navigationBarsPadding()
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag(tab.tag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    when (val route = overlayRoute) {
                        is OverlayRoute.Detail -> {
                            val liveBook = allBooks.firstOrNull { it.id == route.bookId }
                            if (liveBook == null) {
                                LaunchedEffect(route.bookId) {
                                    overlayRoute = OverlayRoute.None
                                }
                            } else {
                                BookDetailScreen(
                                    book = liveBook,
                                    isCheckingAdaptation = isCheckingAdaptation,
                                    onBack = { overlayRoute = OverlayRoute.None },
                                    onEdit = { overlayRoute = OverlayRoute.Editor(editingBookId = liveBook.id) },
                                    onDelete = {
                                        libraryViewModel.deleteBook(liveBook) {
                                            overlayRoute = OverlayRoute.None
                                        }
                                    },
                                    onUpdateProgress = { page ->
                                        libraryViewModel.updateBookProgress(liveBook, page)
                                    },
                                    onUpdateRating = { stars ->
                                        libraryViewModel.updateBookRating(liveBook, stars)
                                    },
                                    onAdjustTimesRead = { delta, resetPages ->
                                        libraryViewModel.adjustTimesRead(liveBook, delta, resetPages)
                                    },
                                    onVerifyAdaptationAi = {
                                        libraryViewModel.verifyBookAdaptationWithAi(liveBook)
                                    },
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                        }

                        is OverlayRoute.Editor -> {
                            val editingBook = route.editingBookId?.let { id -> allBooks.firstOrNull { it.id == id } }
                            BookEditorScreen(
                                existingBook = editingBook,
                                prefilledDraft = route.prefilledDraft,
                                isCheckingAdaptation = isCheckingAdaptation,
                                onScanBarcodeClick = {
                                    libraryViewModel.clearBarcodeLookupError()
                                    overlayRoute = OverlayRoute.Scanner(returnToEditorBookId = route.editingBookId)
                                },
                                onLookupAdaptation = { title, author, onResult ->
                                    libraryViewModel.lookupAdaptationForEditor(title, author, onResult)
                                },
                                onSave = { book ->
                                    libraryViewModel.saveBook(book) {
                                        overlayRoute = if (editingBook != null) {
                                            OverlayRoute.Detail(editingBook.id)
                                        } else {
                                            OverlayRoute.None
                                        }
                                    }
                                },
                                onCancel = {
                                    overlayRoute = if (editingBook != null) {
                                        OverlayRoute.Detail(editingBook.id)
                                    } else {
                                        OverlayRoute.None
                                    }
                                },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }

                        is OverlayRoute.Scanner -> {
                            val baseBook = route.returnToEditorBookId?.let { id -> allBooks.firstOrNull { it.id == id } }
                            BarcodeScannerScreen(
                                isLookingUp = isLookingUpBarcode,
                                lookupError = barcodeLookupError,
                                onClearError = libraryViewModel::clearBarcodeLookupError,
                                onBarcodeSubmitted = { code ->
                                    libraryViewModel.lookupBookByBarcode(
                                        rawBarcode = code,
                                        baseBook = baseBook
                                    ) { populated ->
                                        overlayRoute = OverlayRoute.Editor(
                                            editingBookId = route.returnToEditorBookId,
                                            prefilledDraft = populated
                                        )
                                    }
                                },
                                onBack = {
                                    libraryViewModel.clearBarcodeLookupError()
                                    overlayRoute = if (route.returnToEditorBookId != null) {
                                        OverlayRoute.Editor(editingBookId = route.returnToEditorBookId)
                                    } else {
                                        OverlayRoute.None
                                    }
                                },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }

                        OverlayRoute.None -> {
                            when (activeTab) {
                                MainTab.LIBRARY -> LibraryScreen(
                                    allBooksState = allBooksState,
                                    filteredBooksState = filteredBooksState,
                                    filterState = filterState,
                                    onSearchChange = libraryViewModel::updateSearchQuery,
                                    onStatusFilterChange = libraryViewModel::updateStatusFilter,
                                    onToggleAdaptedOnly = libraryViewModel::toggleAdaptedOnly,
                                    onSortChange = libraryViewModel::updateSortOption,
                                    onBookClick = { book -> overlayRoute = OverlayRoute.Detail(book.id) },
                                    onQuickReread = { book -> libraryViewModel.adjustTimesRead(book, 1, false) },
                                    onAddBookClick = { overlayRoute = OverlayRoute.Editor(editingBookId = null) },
                                    modifier = Modifier.padding(innerPadding)
                                )

                                MainTab.DISCOVER -> DiscoverScreen(
                                    libraryBooks = allBooks,
                                    moodPrompt = moodPrompt,
                                    recommendationsState = recommendationsState,
                                    addedTitles = addedTitles,
                                    onMoodPromptChange = discoverViewModel::updateMoodPrompt,
                                    onGenerateClick = { override ->
                                        discoverViewModel.generateRecommendations(allBooks, override)
                                    },
                                    onAddRecommendation = discoverViewModel::addRecommendationToLibrary,
                                    modifier = Modifier.padding(innerPadding)
                                )

                                MainTab.THEMES -> ThemesProfileScreen(
                                    selectedTheme = selectedTheme,
                                    books = allBooks,
                                    userName = userName,
                                    userEmail = userEmail,
                                    onSelectTheme = libraryViewModel::selectTheme,
                                    onSignOut = {
                                        signOutUser(credentialManager, scope)
                                    },
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
