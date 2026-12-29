package com.hihu.app.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

object SettingsStore {
    private const val PREF = "hihu_settings"
    private const val KEY_BG_URI = "bg_uri"
    private const val KEY_ACCENT = "accent"
    private const val KEY_ACCENT2 = "accent2"
    private const val KEY_DARK = "dark_mode"
    private const val KEY_BG_ALPHA = "bg_alpha" // legacy: image alpha
    private const val KEY_GLASS = "glass_enabled"
    private const val KEY_RADIUS = "corner_radius"
    private const val KEY_BLUR = "bg_blur"
    private const val KEY_AMOLED = "amoled"
    private const val KEY_SETUP_DONE = "setup_done"
    private const val KEY_ICON_ORDER = "icon_order"
    private const val KEY_WALLPAPER_DIM = "wallpaper_dim" // 0=bright, 0.92=dark
    private const val KEY_CARD_OPACITY = "card_opacity"
    private const val KEY_BORDER_ALPHA = "border_alpha"
    private const val KEY_ICON_SHAPE = "icon_shape"
    private const val KEY_GRID_COLUMNS = "grid_columns"
    private const val KEY_SHOW_LABELS = "show_labels"
    private const val KEY_SHOW_RECENT = "show_recent"
    private const val KEY_SHOW_QUICK = "show_quick"
    private const val KEY_SURFACE_MODE = "surface_mode"
    private const val KEY_PRESET = "preset_name"

    var backgroundUri by mutableStateOf<String?>(null); private set
    var accentName by mutableStateOf("Sakura Neon"); private set
    var accent2Name by mutableStateOf("Spirit Cyan"); private set
    var darkMode by mutableStateOf(true); private set
    var bgAlpha by mutableStateOf(0.35f); private set // legacy
    var glassEnabled by mutableStateOf(true); private set
    var cornerRadius by mutableStateOf(18f); private set
    var bgBlur by mutableStateOf(6f); private set
    var amoled by mutableStateOf(false); private set
    var setupDone by mutableStateOf(false); private set
    var iconOrder by mutableStateOf(listOf("browser","music","terminal","files","settings")); private set
    var wallpaperDim by mutableStateOf(0.55f); private set
    var cardOpacity by mutableStateOf(0.72f); private set
    var borderAlpha by mutableStateOf(0.22f); private set
    var iconShape by mutableStateOf("SQUIRCLE"); private set
    var gridColumns by mutableStateOf(4); private set
    var showLabels by mutableStateOf(true); private set
    var showRecent by mutableStateOf(true); private set
    var showQuickSettings by mutableStateOf(true); private set
    var surfaceMode by mutableStateOf("OBSIDIAN"); private set
    var presetName by mutableStateOf("Sakura Neo"); private set

    fun load(context: Context) {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        backgroundUri = p.getString(KEY_BG_URI, null)
        accentName = p.getString(KEY_ACCENT, "Sakura Neon") ?: "Sakura Neon"
        accent2Name = p.getString(KEY_ACCENT2, "Spirit Cyan") ?: "Spirit Cyan"
        darkMode = p.getBoolean(KEY_DARK, true)
        bgAlpha = p.getFloat(KEY_BG_ALPHA, 0.35f)
        glassEnabled = p.getBoolean(KEY_GLASS, true)
        cornerRadius = p.getFloat(KEY_RADIUS, 18f)
        bgBlur = p.getFloat(KEY_BLUR, 6f)
        amoled = p.getBoolean(KEY_AMOLED, false)
        setupDone = p.getBoolean(KEY_SETUP_DONE, false)
        wallpaperDim = p.getFloat(KEY_WALLPAPER_DIM, 0.55f)
        cardOpacity = p.getFloat(KEY_CARD_OPACITY, 0.72f)
        borderAlpha = p.getFloat(KEY_BORDER_ALPHA, 0.22f)
        iconShape = p.getString(KEY_ICON_SHAPE, "SQUIRCLE") ?: "SQUIRCLE"
        gridColumns = p.getInt(KEY_GRID_COLUMNS, 4)
        showLabels = p.getBoolean(KEY_SHOW_LABELS, true)
        showRecent = p.getBoolean(KEY_SHOW_RECENT, true)
        showQuickSettings = p.getBoolean(KEY_SHOW_QUICK, true)
        surfaceMode = p.getString(KEY_SURFACE_MODE, "OBSIDIAN") ?: "OBSIDIAN"
        presetName = p.getString(KEY_PRESET, "Sakura Neo") ?: "Sakura Neo"
        val order = p.getString(KEY_ICON_ORDER, null)
        if (!order.isNullOrBlank()) {
            val items = order.split(",").filter { it.isNotBlank() }
            val base = mutableListOf("browser","music","terminal","files","settings")
            val result = mutableListOf<String>()
            items.forEach { if (it in base && it !in result) result.add(it) }
            base.forEach { if (it !in result) result.add(it) }
            iconOrder = result
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun setBackground(context: Context, uri: String?) { backgroundUri = uri; prefs(context).edit().putString(KEY_BG_URI, uri).apply() }
    fun setAccent(context: Context, name: String) { accentName = name; prefs(context).edit().putString(KEY_ACCENT, name).apply() }
    fun setAccent2(context: Context, name: String) { accent2Name = name; prefs(context).edit().putString(KEY_ACCENT2, name).apply() }
    fun setDark(context: Context, value: Boolean) { darkMode = value; prefs(context).edit().putBoolean(KEY_DARK, value).apply() }
    fun setBgAlpha(context: Context, value: Float) { bgAlpha = value; prefs(context).edit().putFloat(KEY_BG_ALPHA, value).apply() }
    fun setGlass(context: Context, value: Boolean) { glassEnabled = value; prefs(context).edit().putBoolean(KEY_GLASS, value).apply() }
    fun setCornerRadius(context: Context, value: Float) { cornerRadius = value; prefs(context).edit().putFloat(KEY_RADIUS, value).apply() }
    fun setBgBlur(context: Context, value: Float) { bgBlur = value; prefs(context).edit().putFloat(KEY_BLUR, value).apply() }
    fun setAmoled(context: Context, value: Boolean) { amoled = value; prefs(context).edit().putBoolean(KEY_AMOLED, value).apply() }
    fun setSetupDone(context: Context, value: Boolean) { setupDone = value; prefs(context).edit().putBoolean(KEY_SETUP_DONE, value).apply() }
    fun setWallpaperDim(context: Context, value: Float) { wallpaperDim = value; prefs(context).edit().putFloat(KEY_WALLPAPER_DIM, value).apply() }
    fun setCardOpacity(context: Context, value: Float) { cardOpacity = value; prefs(context).edit().putFloat(KEY_CARD_OPACITY, value).apply() }
    fun setBorderAlpha(context: Context, value: Float) { borderAlpha = value; prefs(context).edit().putFloat(KEY_BORDER_ALPHA, value).apply() }
    fun setIconShape(context: Context, value: String) { iconShape = value; prefs(context).edit().putString(KEY_ICON_SHAPE, value).apply() }
    fun setGridColumns(context: Context, value: Int) { gridColumns = value; prefs(context).edit().putInt(KEY_GRID_COLUMNS, value).apply() }
    fun setShowLabels(context: Context, value: Boolean) { showLabels = value; prefs(context).edit().putBoolean(KEY_SHOW_LABELS, value).apply() }
    fun setShowRecent(context: Context, value: Boolean) { showRecent = value; prefs(context).edit().putBoolean(KEY_SHOW_RECENT, value).apply() }
    fun setShowQuickSettings(context: Context, value: Boolean) { showQuickSettings = value; prefs(context).edit().putBoolean(KEY_SHOW_QUICK, value).apply() }
    fun setSurfaceMode(context: Context, value: String) { surfaceMode = value; prefs(context).edit().putString(KEY_SURFACE_MODE, value).apply() }
    fun setPresetName(context: Context, value: String) { presetName = value; prefs(context).edit().putString(KEY_PRESET, value).apply() }

    fun moveIcon(context: Context, from: Int, to: Int) {
        val list = iconOrder.toMutableList()
        if (from !in list.indices || to !in list.indices) return
        val item = list.removeAt(from)
        list.add(to, item)
        iconOrder = list
        prefs(context).edit().putString(KEY_ICON_ORDER, list.joinToString(",")).apply()
    }

    fun applyPreset(context: Context, name: String) {
        when (name) {
            "Sakura Neo" -> { setPresetName(context,name); setSurfaceMode(context,"OBSIDIAN"); setDark(context,true); setAmoled(context,false); setGlass(context,true); setAccent(context,"Sakura Neon"); setAccent2(context,"Spirit Cyan"); setWallpaperDim(context,0.55f); setCardOpacity(context,0.72f); setCornerRadius(context,18f); setBorderAlpha(context,0.22f); setBgBlur(context,6f) }
            "Emerald Obsidian" -> { setPresetName(context,name); setSurfaceMode(context,"AMOLED"); setDark(context,true); setAmoled(context,true); setGlass(context,false); setAccent(context,"Emerald"); setAccent2(context,"Mint"); setWallpaperDim(context,0.68f); setCardOpacity(context,0.88f); setCornerRadius(context,14f); setBorderAlpha(context,0.18f); setBgBlur(context,4f) }
            "Cyber Violet" -> { setPresetName(context,name); setSurfaceMode(context,"GLASS"); setDark(context,true); setAmoled(context,false); setGlass(context,true); setAccent(context,"Violet"); setAccent2(context,"Cyan"); setWallpaperDim(context,0.50f); setCardOpacity(context,0.58f); setCornerRadius(context,20f); setBorderAlpha(context,0.28f); setBgBlur(context,10f) }
            "Solar Amber" -> { setPresetName(context,name); setSurfaceMode(context,"AMOLED"); setDark(context,true); setAmoled(context,true); setGlass(context,false); setAccent(context,"Sunset"); setAccent2(context,"Sakura Neon"); setWallpaperDim(context,0.72f); setCardOpacity(context,0.90f); setCornerRadius(context,8f); setBorderAlpha(context,0.16f); setBgBlur(context,2f) }
            "Arctic Frost" -> { setPresetName(context,name); setSurfaceMode(context,"LIGHT"); setDark(context,false); setAmoled(context,false); setGlass(context,true); setAccent(context,"Sky"); setAccent2(context,"Ocean"); setWallpaperDim(context,0.15f); setCardOpacity(context,0.82f); setCornerRadius(context,22f); setBorderAlpha(context,0.10f); setBgBlur(context,8f) }
            "Ghost Mono" -> { setPresetName(context,name); setSurfaceMode(context,"AMOLED"); setDark(context,true); setAmoled(context,true); setGlass(context,false); setAccent(context,"Mono"); setAccent2(context,"Silver"); setWallpaperDim(context,0.78f); setCardOpacity(context,0.92f); setCornerRadius(context,6f); setBorderAlpha(context,0.12f); setBgBlur(context,0f) }
        }
    }

    fun exportJson(): String {
        val o = JSONObject()
        o.put("presetName", presetName)
        o.put("surfaceMode", surfaceMode)
        o.put("accent", accentName)
        o.put("accent2", accent2Name)
        o.put("darkMode", darkMode)
        o.put("amoled", amoled)
        o.put("glass", glassEnabled)
        o.put("wallpaperDim", wallpaperDim.toDouble())
        o.put("bgBlur", bgBlur.toDouble())
        o.put("cardOpacity", cardOpacity.toDouble())
        o.put("borderAlpha", borderAlpha.toDouble())
        o.put("cornerRadius", cornerRadius.toDouble())
        o.put("iconShape", iconShape)
        o.put("gridColumns", gridColumns)
        o.put("showLabels", showLabels)
        o.put("showRecent", showRecent)
        o.put("showQuickSettings", showQuickSettings)
        o.put("backgroundUri", backgroundUri ?: "")
        return o.toString(2)
    }

    fun importJson(context: Context, raw: String): Boolean {
        return try {
            val o = JSONObject(raw)
            presetName = o.optString("presetName", presetName); prefs(context).edit().putString(KEY_PRESET, presetName).apply()
            surfaceMode = o.optString("surfaceMode", surfaceMode); prefs(context).edit().putString(KEY_SURFACE_MODE, surfaceMode).apply()
            setAccent(context, o.optString("accent", accentName))
            setAccent2(context, o.optString("accent2", accent2Name))
            setDark(context, o.optBoolean("darkMode", darkMode))
            setAmoled(context, o.optBoolean("amoled", amoled))
            setGlass(context, o.optBoolean("glass", glassEnabled))
            setWallpaperDim(context, o.optDouble("wallpaperDim", wallpaperDim.toDouble()).toFloat())
            setBgBlur(context, o.optDouble("bgBlur", bgBlur.toDouble()).toFloat())
            setCardOpacity(context, o.optDouble("cardOpacity", cardOpacity.toDouble()).toFloat())
            setBorderAlpha(context, o.optDouble("borderAlpha", borderAlpha.toDouble()).toFloat())
            setCornerRadius(context, o.optDouble("cornerRadius", cornerRadius.toDouble()).toFloat())
            setIconShape(context, o.optString("iconShape", iconShape))
            setGridColumns(context, o.optInt("gridColumns", gridColumns))
            setShowLabels(context, o.optBoolean("showLabels", showLabels))
            setShowRecent(context, o.optBoolean("showRecent", showRecent))
            setShowQuickSettings(context, o.optBoolean("showQuickSettings", showQuickSettings))
            val bg = o.optString("backgroundUri", "")
            if (bg.isNotBlank()) setBackground(context, bg)
            true
        } catch (_: Exception) { false }
    }

    fun accentColor(): androidx.compose.ui.graphics.Color = parseAccent(accentName)
    fun accent2Color(): androidx.compose.ui.graphics.Color = parseAccent(accent2Name)

    fun parseAccent(name: String): androidx.compose.ui.graphics.Color = when (name) {
        "Sakura Neon" -> androidx.compose.ui.graphics.Color(0xFFFF4D8D)
        "Coral" -> androidx.compose.ui.graphics.Color(0xFFFC7C6C)
        "Emerald" -> androidx.compose.ui.graphics.Color(0xFF10B981)
        "Sakura" -> androidx.compose.ui.graphics.Color(0xFFF48FB1)
        "Sky" -> androidx.compose.ui.graphics.Color(0xFF38BDF8)
        "Violet" -> androidx.compose.ui.graphics.Color(0xFFA855F7)
        "Sunset" -> androidx.compose.ui.graphics.Color(0xFFF59E0B)
        "Pink" -> androidx.compose.ui.graphics.Color(0xFFFF5FA2)
        "Cyan" -> androidx.compose.ui.graphics.Color(0xFF22D3EE)
        "Spirit Cyan" -> androidx.compose.ui.graphics.Color(0xFF38BDF8)
        "Mint" -> androidx.compose.ui.graphics.Color(0xFF34D399)
        "Ocean" -> androidx.compose.ui.graphics.Color(0xFF0EA5E9)
        "Mono" -> androidx.compose.ui.graphics.Color(0xFFE2E8F0)
        "Silver" -> androidx.compose.ui.graphics.Color(0xFF94A3B8)
        else -> androidx.compose.ui.graphics.Color(0xFFFF4D8D)
    }
}
