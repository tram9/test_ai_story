package com.example.themekit.ui.apply

import android.app.WallpaperManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.themekit.data.apply.ApplyResult
import com.example.themekit.data.apply.IconPinCallbackReceiver
import com.example.themekit.data.apply.IconShortcutApplier
import com.example.themekit.data.apply.WallpaperApplier
import com.example.themekit.data.apply.WidgetApplier
import com.example.themekit.data.apply.bestImageUrl
import com.example.themekit.data.apply.widgetBackgroundUrl
import com.example.themekit.data.apps.InstalledApp
import com.example.themekit.data.apps.InstalledAppsProvider
import com.example.themekit.data.diy.DiyIconFactory
import com.example.themekit.data.model.ContentType
import com.example.themekit.data.model.IconSpec
import com.example.themekit.data.model.ResourceDetail
import com.example.themekit.data.model.WidgetSpec
import com.example.themekit.data.mytheme.MyThemeStore
import com.example.themekit.data.mytheme.SavedItem
import com.example.themekit.data.mytheme.SavedKind
import com.example.themekit.data.repository.ContentRepository
import com.example.themekit.ui.navigation.ApplyRoute
import com.example.themekit.ui.widgets.isSupported
import com.example.themekit.widget.WidgetPinCallbackReceiver
import com.example.themekit.widget.WidgetSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Giá trị `ApplyRoute.type` cho bộ icon tự thiết kế; khoá là khoá của [DiyIconFactory.export]. */
const val DIY_ICONS_TYPE = "diy_icons"

/** Các tab của màn Install; [THEMES] (xem trước cả theme) chỉ có khi mở từ My Theme. */
enum class InstallTab(val label: String) {
    THEMES("Themes"),
    WALLPAPERS("Wallpapers"),
    ICONS("Icons"),
    WIDGET("Widget"),
}

/** Một dòng của tab Icons: icon theme và app mà nó mở. */
data class IconRow(
    /** Icon theme kèm app mà theme gợi ý ([IconSpec.target] cũng là khoá của dòng). */
    val spec: IconSpec,
    /** Nhãn shortcut. */
    val label: String,
    /** App sẽ được mở; null = chưa gán (máy không có app theme gợi ý). */
    val app: InstalledApp? = null,
) {
    val id: String get() = spec.target
}

/** Thông báo lỗi nổi ngắn; [id] khác nhau để cùng nội dung vẫn hiện lại. */
data class InstallBanner(val text: String, val id: Long = System.nanoTime())

/** Popup báo cài xong. [tab] là tab vừa làm, để "Continue Setup" sang tab kế tiếp. */
enum class InstallSuccess(val tab: InstallTab) {
    WALLPAPER(InstallTab.WALLPAPERS),
    ICON(InstallTab.ICONS),
    WIDGET(InstallTab.WIDGET),
}

data class InstallState(
    val detail: ResourceDetail? = null,
    val loading: Boolean = true,
    val error: String? = null,
    /** Chỉ các tab mà theme thực sự có dữ liệu. */
    val tabs: List<InstallTab> = InstallTab.entries - InstallTab.THEMES,
    val tab: InstallTab = InstallTab.WALLPAPERS,
    val iconRows: List<IconRow> = emptyList(),
    /** App đã cài, để chọn app cho từng icon. */
    val apps: List<InstalledApp> = emptyList(),
    /** Id các dòng đang được tick. */
    val selected: Set<String> = emptySet(),
    /** Id các dòng launcher đã xác nhận thêm. */
    val applied: Set<String> = emptySet(),
    val widgets: List<WidgetSpec> = emptyList(),
    /** Đang đặt hình nền hoặc ghim widget. */
    val busy: Boolean = false,
    /** Tiến độ ghim icon lần lượt; null khi không ghim. */
    val iconProgress: IconPinProgress? = null,
    val banner: InstallBanner? = null,
    val success: InstallSuccess? = null,
    /** Mở từ màn Icons Set hoặc DIY Icons: chỉ có phần icon. */
    val iconSet: Boolean = false,
    /** Bộ icon tự thiết kế ở màn DIY Icons. */
    val diy: Boolean = false,
    /** Ảnh ghép của cả theme, cho tab Themes. */
    val themePreview: String = "",
    /** Package gán cho từng dòng lúc mới mở màn. */
    val initialApps: Map<String, String?> = emptyMap(),
) {
    /** Các dòng còn tick được: đã gán app và chưa thêm. */
    val selectableIcons: Set<String>
        get() = iconRows.filter { it.app != null && it.id !in applied }.map { it.id }.toSet()

    /** Dòng đã đổi app nhưng chưa Apply. */
    val unsavedChoices: Map<String, String>
        get() = iconRows.mapNotNull { row ->
            val app = row.app?.packageName ?: return@mapNotNull null
            if (row.id in applied || app == initialApps[row.id]) null else row.id to app
        }.toMap()
}

/** [current]/[total]: đang hỏi icon thứ mấy. */
data class IconPinProgress(val current: Int, val total: Int, val currentLabel: String = "")

class ApplyThemeViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: ContentRepository,
    private val wallpaper: WallpaperApplier,
    private val icon: IconShortcutApplier,
    private val widget: WidgetApplier,
    private val appsProvider: InstalledAppsProvider,
    private val drafts: IconDraftStore,
    private val diyIcons: DiyIconFactory,
    private val myThemes: MyThemeStore,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<ApplyRoute>()
    private val diy = route.type == DIY_ICONS_TYPE
    private val type: ContentType = if (diy) ContentType.ICON else ContentType.fromPath(route.type)
    /** Khoá nhớ app đã gán; bộ DIY đổi khoá mỗi lần tạo nên dùng chung một khoá. */
    private val draftKey = if (diy) DIY_ICONS_TYPE else route.key

    private val _state = MutableStateFlow(InstallState(iconSet = type == ContentType.ICON, diy = diy))
    val state: StateFlow<InstallState> = _state.asStateFlow()

    // Trạng thái ghim icon lần lượt (xem phần cuối file).
    private val pinQueue = ArrayDeque<Pair<String, IconSpec>>()
    private var pinTotal = 0
    private var requestedCount = 0
    private var confirmedCount = 0
    /** Package đang chờ launcher xác nhận -> id dòng. */
    private val pendingRows = mutableMapOf<String, String>()
    private var widgetRequested = false
    /** Mẫu và cỡ đang chờ launcher xác nhận, để ghi vào My Theme. */
    private var requestedWidget: Pair<WidgetSpec, WidgetSize>? = null
    private var awaitingDialog = false
    private var sawPause = false
    private var fallbackJob: Job? = null

    init {
        load()
        // Cài được bất cứ phần nào (popup thành công hiện lên) thì đưa vào My Theme.
        viewModelScope.launch {
            _state.map { it.success }.distinctUntilChanged().filterNotNull().collect(::saveToMyTheme)
        }
        viewModelScope.launch {
            IconPinCallbackReceiver.pinned.collect { pkg ->
                val row = pendingRows.remove(pkg) ?: return@collect
                // Đang ghim hàng loạt thì popup đợi đến icon cuối; callback tới muộn thì hiện ngay.
                val running = _state.value.iconProgress != null
                if (running) confirmedCount++
                _state.update {
                    it.copy(
                        applied = it.applied + row,
                        selected = it.selected - row,
                        success = if (running) it.success else InstallSuccess.ICON,
                    )
                }
            }
        }
        viewModelScope.launch {
            WidgetPinCallbackReceiver.added.collect {
                if (widgetRequested) {
                    widgetRequested = false
                    _state.update { it.copy(success = InstallSuccess.WIDGET) }
                }
            }
        }
    }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val apps = runCatching { appsProvider.launchableApps() }.getOrDefault(emptyList())
                val installed = apps.associateBy { it.packageName }
                val d = if (diy) {
                    diyIcons.load(route.key, apps.associate { it.packageName to it.label })
                } else {
                    repository.resource(type, route.key)
                }
                val filled = if (d.bestImageUrl() == null && route.thumb.isNotBlank()) {
                    d.copy(thumbUrl = route.thumb, previewUrls = listOf(route.thumb))
                } else d

                // Một app có thể có nhiều ảnh icon -> lấy ảnh đầu; icon đã gán được app xếp trước.
                val iconSet = type == ContentType.ICON
                val draft = drafts.get(draftKey)
                val rows = filled.icons.distinctBy { it.target }.map { spec ->
                    val chosen = draft[spec.target]?.let(installed::get)
                    val app = chosen ?: installed[spec.target]
                    val label = if (chosen != null && chosen.packageName != spec.target) {
                        chosen.label
                    } else {
                        spec.title.ifBlank { app?.label ?: spec.target.substringAfterLast('.') }
                    }
                    IconRow(spec, label, app)
                }.sortedBy { it.app == null }

                // Cùng bộ lọc với tab Widget: bỏ loại app chưa dựng được (pin, thời tiết...) và mẫu không có nền.
                val widgets = filled.widgets.ifEmpty { listOfNotNull(filled.widget) }
                    .filter { it.isSupported() }
                    .distinctBy { Triple(it.backgroundSmall, it.backgroundMedium, it.backgroundLarge) }

                val preview = route.thumb.ifBlank { filled.thumbUrl }
                val wallpaperTab = InstallTab.WALLPAPERS.takeIf { !iconSet && filled.bestImageUrl() != null }
                val fromMyTheme = route.fromMyTheme && !iconSet
                // Thứ tự theo thiết kế: từ My Theme thì Themes đứng đầu và hình nền xuống cuối.
                val tabs = listOfNotNull(
                    InstallTab.THEMES.takeIf { fromMyTheme && preview.isNotBlank() },
                    wallpaperTab.takeUnless { fromMyTheme },
                    InstallTab.ICONS.takeIf { rows.isNotEmpty() },
                    InstallTab.WIDGET.takeIf { !iconSet && widgets.isNotEmpty() },
                    wallpaperTab.takeIf { fromMyTheme },
                )
                _state.update {
                    it.copy(
                        detail = filled,
                        themePreview = preview,
                        loading = false,
                        error = if (tabs.isEmpty()) "There is nothing to install here" else null,
                        tabs = tabs,
                        tab = tabs.firstOrNull { tab -> tab.name == route.tab }
                            ?: tabs.firstOrNull() ?: InstallTab.WALLPAPERS,
                        iconRows = rows,
                        initialApps = rows.associate { row -> row.id to row.app?.packageName },
                        // Thiết kế mở màn Selected Icons với mọi app có trên máy đã được tick.
                        // Riêng bộ tự thiết kế mở ra chưa tick gì.
                        selected = if (iconSet && !diy) rows.filter { row -> row.app != null }.map { row -> row.id }.toSet()
                        else emptySet(),
                        apps = apps,
                        widgets = widgets,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    fun selectTab(tab: InstallTab) = _state.update { it.copy(tab = tab) }

    fun toggleIcon(id: String) = _state.update {
        if (id !in it.selectableIcons) it
        else it.copy(selected = if (id in it.selected) it.selected - id else it.selected + id)
    }

    fun toggleAllIcons() = _state.update {
        val all = it.selectableIcons
        it.copy(selected = if (it.selected.containsAll(all)) emptySet() else all)
    }

    /** Đổi app mà icon [id] sẽ mở; [applyNow] khi người dùng bấm Apply trên dòng chưa gán. */
    fun assignApp(id: String, app: InstalledApp, applyNow: Boolean) {
        val current = _state.value.iconRows.firstOrNull { it.id == id } ?: return
        // Lưu lại đúng app đang có thì không đổi gì.
        if (current.app?.packageName == app.packageName && !applyNow) return
        _state.update { s ->
            s.copy(
                iconRows = s.iconRows.map { row ->
                    // Nhãn đi theo app được mở, trừ khi chọn đúng app theme gợi ý.
                    if (row.id != id) row else row.copy(
                        app = app,
                        label = if (app.packageName == row.spec.target) row.spec.title.ifBlank { app.label } else app.label,
                    )
                },
                // Dòng đã Applied mà đổi app thì mở lại nút Apply nhưng chưa tick (theo thiết kế).
                selected = if (id in s.applied) s.selected - id else s.selected + id,
                applied = s.applied - id,
            )
        }
        if (applyNow) _state.value.iconRows.firstOrNull { it.id == id }?.let(::applyIcon)
    }

    /** "Leave": rời màn nhưng nhớ các app đã gán để lần sau mở lại bộ này. */
    fun keepChoices() = drafts.keep(draftKey, _state.value.unsavedChoices)

    fun applyIcon(row: IconRow) = startIconPinning(listOf(row))

    fun applySelectedIcons() {
        val s = _state.value
        startIconPinning(s.iconRows.filter { it.id in s.selected && it.id !in s.applied })
    }

    /** [flags] = WallpaperManager.FLAG_SYSTEM và/hoặc FLAG_LOCK. */
    fun applyWallpaper(flags: Int) {
        val d = _state.value.detail ?: return
        runBusy(InstallSuccess.WALLPAPER) { wallpaper.apply(d, flags) }
    }

    /** Popup chỉ hiện khi launcher báo người dùng đã đồng ý thêm. */
    fun addWidget(spec: WidgetSpec, size: WidgetSize) {
        val d = _state.value.detail ?: return
        widgetRequested = true
        requestedWidget = spec to size
        runBusy(success = null) { widget.apply(d.copy(widget = spec), size) }
    }

    /** Ảnh nền để xem trước mẫu [spec] ở cỡ [size]. */
    fun widgetBackground(spec: WidgetSpec, size: WidgetSize): String? =
        _state.value.detail?.copy(widget = spec)?.widgetBackgroundUrl(size)

    private fun runBusy(success: InstallSuccess?, block: suspend () -> ApplyResult) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val failure = when (val result = block()) {
                ApplyResult.Success -> null
                ApplyResult.NotSupported -> "Not supported on this device"
                is ApplyResult.Failure -> result.message
            }
            _state.update {
                it.copy(
                    busy = false,
                    success = if (failure == null) success ?: it.success else it.success,
                    banner = failure?.let { text -> InstallBanner(text) } ?: it.banner,
                )
            }
        }
    }

    /** "Continue Setup": sang tab kế tiếp; ở tab cuối thì chỉ đóng popup. */
    fun continueSetup() = _state.update {
        val done = it.success ?: return@update it
        // Cài từ tab Themes thì đi tiếp từ đó sang Icons.
        val current = if (it.tab == InstallTab.THEMES) InstallTab.THEMES else done.tab
        val next = it.tabs.getOrNull(it.tabs.indexOf(current) + 1)
        it.copy(success = null, tab = next ?: it.tab)
    }

    fun dismissSuccess() = _state.update { it.copy(success = null) }

    // ---- Ghim icon LẦN LƯỢT: mỗi lần một hộp thoại, chờ người dùng trả lời rồi mới hỏi icon tiếp ----
    // (Gọi requestPinShortcut liên tục thì nhiều launcher chỉ hiện hộp thoại cuối cùng.)

    private fun startIconPinning(rows: List<IconRow>) {
        val items = rows.mapNotNull { row ->
            row.app?.let { app -> row.id to IconSpec(row.label, row.spec.url, app.packageName) }
        }
        if (items.isEmpty() || _state.value.iconProgress != null) return
        pinQueue.clear()
        pinQueue.addAll(items)
        pinTotal = items.size
        requestedCount = 0
        confirmedCount = 0
        _state.update { it.copy(iconProgress = IconPinProgress(0, pinTotal)) }
        pinNextIcon()
    }

    private fun pinNextIcon() {
        val (rowId, spec) = pinQueue.removeFirstOrNull() ?: return finishIconPinning()
        val index = pinTotal - pinQueue.size
        _state.update {
            it.copy(iconProgress = IconPinProgress(index, pinTotal, spec.title))
        }
        viewModelScope.launch {
            pendingRows[spec.target] = rowId
            // Gán sang app khác thì thêm id dòng, để hai icon cùng mở một app không ghi đè nhau.
            // Bộ tự thiết kế có khoá riêng mỗi lần, để không đè lên shortcut đã thêm trước đó.
            val shortcutId = when {
                diy -> "diy_${route.key}_${rowId}_${spec.target}"
                rowId == spec.target -> "icon_${spec.target}"
                else -> "icon_${rowId}_${spec.target}"
            }
            if (!icon.pinOne(spec, shortcutId)) {
                pinNextIcon()
                return@launch
            }
            requestedCount++
            awaitingDialog = true
            sawPause = false
            // Launcher không hiện hộp thoại (Android 7, một số launcher tự thêm) -> không có pause/resume.
            fallbackJob?.cancel()
            fallbackJob = launch {
                delay(DIALOG_WAIT_MS)
                if (awaitingDialog && !sawPause) {
                    awaitingDialog = false
                    pinNextIcon()
                }
            }
        }
    }

    /** Màn hình bị che bởi hộp thoại của launcher. */
    fun onHostPaused() {
        if (awaitingDialog) sawPause = true
    }

    /** Hộp thoại đã đóng (Thêm hoặc Huỷ) -> hỏi icon tiếp theo. */
    fun onHostResumed() {
        if (!awaitingDialog || !sawPause) return
        awaitingDialog = false
        fallbackJob?.cancel()
        viewModelScope.launch {
            delay(NEXT_DIALOG_DELAY_MS)
            pinNextIcon()
        }
    }

    fun stopIconPinning() {
        pinQueue.clear()
        if (!awaitingDialog) return
        awaitingDialog = false
        fallbackJob?.cancel()
        finishIconPinning()
    }

    private fun finishIconPinning() {
        awaitingDialog = false
        _state.update {
            it.copy(
                iconProgress = null,
                success = if (confirmedCount > 0) InstallSuccess.ICON else it.success,
                banner = if (requestedCount > 0) it.banner else InstallBanner("Couldn't add the shortcut"),
            )
        }
    }

    fun consumeBanner() = _state.update { it.copy(banner = null) }

    private suspend fun saveToMyTheme(success: InstallSuccess) {
        val detail = _state.value.detail ?: return
        // Bộ tự thiết kế nằm trong cache và bị thay khi tạo bộ mới -> giữ bản riêng.
        if (diy) diyIcons.keep(route.key)
        val icons = if (diy) {
            diyIcons.load(route.key, emptyMap()).icons.map { it.url }.take(6)
        } else {
            detail.icons.distinctBy { it.target }.take(6).map { it.url }
        }
        val item = SavedItem(
            kind = SavedKind.ICONS,
            key = route.key,
            title = detail.title,
            thumbUrl = _state.value.themePreview,
            icons = icons,
            diy = diy,
        )
        if (type == ContentType.ICON) {
            myThemes.save(item)
            return
        }
        myThemes.save(item.copy(kind = SavedKind.THEME, icons = emptyList()))

        // Phần vừa cài từ theme cũng hiện ở tab riêng của nó.
        val part = item.copy(themeKey = route.key, themeThumb = item.thumbUrl)
        when (success) {
            InstallSuccess.ICON -> myThemes.save(part)
            InstallSuccess.WIDGET -> requestedWidget?.let { (spec, size) ->
                // Một theme có nhiều mẫu widget nên khoá kèm ảnh nền của mẫu.
                val background = spec.backgroundSmall ?: spec.backgroundMedium ?: spec.backgroundLarge
                myThemes.save(
                    part.copy(
                        kind = SavedKind.WIDGET,
                        key = "${route.key}/$background",
                        icons = emptyList(),
                        widget = spec,
                        widgetSize = size,
                    ),
                )
            }
            InstallSuccess.WALLPAPER -> detail.bestImageUrl()?.let { url ->
                myThemes.save(part.copy(kind = SavedKind.WALLPAPER, thumbUrl = url, icons = emptyList()))
            }
        }
    }

    private companion object {
        const val DIALOG_WAIT_MS = 2500L
        const val NEXT_DIALOG_DELAY_MS = 350L
    }
}
