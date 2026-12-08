package at.cip.arcaneclock

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class PreferenceClockStore(context: Context) : ClockStore {
    private val preferences = context.getSharedPreferences("clock", Context.MODE_PRIVATE)
    override fun load(): ClockState {
        val raw = preferences.getString("people_v1", null) ?: return ClockState()
        val array = JSONArray(raw)
        val people = (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            Person(item.getString("id"), item.getString("name"),
                Place.entries.firstOrNull { it.name == item.getString("place") } ?: Place.UNKNOWN,
                item.getInt("color"))
        }
        require(people.size <= MAX_PEOPLE && people.map { it.id }.distinct().size == people.size &&
            people.map { it.color }.distinct().size == people.size &&
            people.all { it.id.isNotBlank() && it.name.isNotBlank() && it.name.length <= 20 && it.color in 0 until MAX_PEOPLE })
        return ClockState(people)
    }
    override fun save(state: ClockState): Boolean {
        val array = JSONArray()
        state.people.forEach {
            array.put(JSONObject().put("id", it.id).put("name", it.name).put("place", it.place.name).put("color", it.color))
        }
        return try { preferences.edit().putString("people_v1", array.toString()).commit() }
        catch (_: Exception) { false }
    }
}
