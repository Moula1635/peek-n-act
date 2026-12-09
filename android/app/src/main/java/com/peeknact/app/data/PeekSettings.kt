package com.peeknact.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TapBehavior(val label: String) { OPEN_APP("Open the app"), PEEK("Open the Peek card") }

enum class LongPressBehavior(val label: String, val detail: String) {
    PEEK("Open the Peek card", "See the full item, then choose an action"),
    TOP_ACTION("Run my top action", "Expert mode: one gesture, with Undo"),
    RADIAL("Radial menu", "Hold, drag toward an action, release"),
}

data class SettingsState(
    val tap: TapBehavior = TapBehavior.OPEN_APP,
    val longPress: LongPressBehavior = LongPressBehavior.PEEK,
    val undoSeconds: Int = 5,
    val showChips: Boolean = true,
    val haptics: Boolean = true,
    val actions: Map<AppCategory, List<ActionId>> = ActionCatalog.defaults,
    val onboarded: Boolean = false,
) {
    fun actionsFor(category: AppCategory): List<ActionId> =
        actions[category]?.takeIf { it.isNotEmpty() } ?: ActionCatalog.defaults.getValue(category)

    /** The action a swipe-right in the Triage Deck or "Run my top action" runs: the first one without input. */
    fun topAction(category: AppCategory): ActionId? =
        actionsFor(category).firstOrNull { ActionCatalog.spec(it).input == InputKind.None }
}

object PeekSettings {
    private lateinit var prefs: SharedPreferences
    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()
    val current: SettingsState get() = _state.value

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.getSharedPreferences("peek_settings", Context.MODE_PRIVATE)
        val actions = AppCategory.entries.associateWith { cat ->
            prefs.getString("actions_${cat.name}", null)
                ?.split(',')?.mapNotNull { n -> runCatching { ActionId.valueOf(n) }.getOrNull() }
                ?.filter { it in ActionCatalog.available(cat) }
                ?: ActionCatalog.defaults.getValue(cat)
        }
        _state.value = SettingsState(
            tap = runCatching { TapBehavior.valueOf(prefs.getString("tap", null)!!) }.getOrDefault(TapBehavior.OPEN_APP),
            longPress = runCatching { LongPressBehavior.valueOf(prefs.getString("long", null)!!) }.getOrDefault(LongPressBehavior.PEEK),
            undoSeconds = prefs.getInt("undo", 5),
            showChips = prefs.getBoolean("chips", true),
            haptics = prefs.getBoolean("haptics", true),
            actions = actions,
            onboarded = prefs.getBoolean("onboarded", false),
        )
    }

    fun update(transform: (SettingsState) -> SettingsState) {
        val s = transform(_state.value)
        _state.value = s
        if (!::prefs.isInitialized) return
        prefs.edit().apply {
            putString("tap", s.tap.name)
            putString("long", s.longPress.name)
            putInt("undo", s.undoSeconds)
            putBoolean("chips", s.showChips)
            putBoolean("haptics", s.haptics)
            putBoolean("onboarded", s.onboarded)
            s.actions.forEach { (cat, list) -> putString("actions_${cat.name}", list.joinToString(",") { it.name }) }
        }.apply()
    }

    fun setActions(category: AppCategory, list: List<ActionId>) =
        update { it.copy(actions = it.actions + (category to list)) }

    fun resetActions() = update { it.copy(actions = ActionCatalog.defaults) }
}
