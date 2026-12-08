package at.cip.arcaneclock

enum class Place(val label: String, val glyph: String) {
    HOME("Zuhause", "⌂"), SCHOOL("Schule", "✦"), WORK("Arbeit", "⚒"),
    ON_THE_WAY("Unterwegs", "➶"), UNKNOWN("Unbekannt", "?"),
    TRAVEL("Auf Reisen", "☾"), LEISURE("Freizeit", "❋"), FRIENDS("Freunde", "♡")
}

data class Person(val id: String, val name: String, val place: Place = Place.UNKNOWN, val color: Int = 0)
data class ClockState(val people: List<Person> = emptyList())
sealed interface ClockEvent {
    data class Add(val id: String, val name: String) : ClockEvent
    data class Rename(val id: String, val name: String) : ClockEvent
    data class Move(val id: String, val place: Place) : ClockEvent
    data class Remove(val id: String) : ClockEvent
}
const val MAX_PEOPLE = 8
fun reduce(state: ClockState, event: ClockEvent): ClockState {
    val people = state.people
    fun validName(name: String) = name.trim().takeIf { it.isNotEmpty() && it.length <= 20 }
    return when (event) {
        is ClockEvent.Add -> {
            val name = validName(event.name)
            if (name == null || event.id.isBlank() || people.size >= MAX_PEOPLE || people.any { it.id == event.id }) state
            else ClockState(people + Person(event.id, name, color = (0 until MAX_PEOPLE).first { c -> people.none { it.color == c } }))
        }
        is ClockEvent.Rename -> {
            val name = validName(event.name) ?: return state
            ClockState(people.map { if (it.id == event.id) it.copy(name = name) else it })
        }
        is ClockEvent.Move -> ClockState(people.map { if (it.id == event.id) it.copy(place = event.place) else it })
        is ClockEvent.Remove -> ClockState(people.filterNot { it.id == event.id })
    }
}
interface ClockStore {
    fun load(): ClockState
    fun save(state: ClockState): Boolean
}
/** Persist before exposing a new state. A failed write does not mutate the visible clock. */
class ClockSession(private val store: ClockStore) {
    var state = store.load()
        private set
    fun dispatch(event: ClockEvent): Boolean {
        val next = reduce(state, event)
        if (next == state) return true
        if (!store.save(next)) return false
        state = next
        return true
    }
}
fun handAngle(place: Place, index: Int, count: Int): Float =
    place.ordinal * 45f + (index - (count - 1) / 2f) * minOf(8f, 30f / maxOf(1, count - 1))
fun nearestAngle(previous: Float, target: Float): Float =
    previous + (((target - previous + 180f) % 360f + 360f) % 360f - 180f)
