package at.cip.arcaneclock

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class ClockModelTest {
    private class Store : ClockStore {
        var persisted = ClockState()
        var fail = false
        override fun load() = persisted
        override fun save(state: ClockState): Boolean {
            if (fail) return false
            persisted = state
            return true
        }
    }
    @Test fun unknownAndIndependentHands() {
        val s = ClockSession(Store())
        s.dispatch(ClockEvent.Add("a", "Ada"))
        s.dispatch(ClockEvent.Add("b", "Ben"))
        assertTrue(s.state.people.all { it.place == Place.UNKNOWN })
        s.dispatch(ClockEvent.Move("a", Place.WORK))
        assertEquals(Place.UNKNOWN, s.state.people.single { it.id == "b" }.place)
        assertEquals(Place.WORK, s.state.people.single { it.id == "a" }.place)
    }
    @Test fun failedPersistenceDoesNotChangeClockAndRestartRestores() {
        val store = Store()
        val session = ClockSession(store)
        session.dispatch(ClockEvent.Add("a", "Ada"))
        store.fail = true
        assertFalse(session.dispatch(ClockEvent.Move("a", Place.WORK)))
        assertEquals(Place.UNKNOWN, session.state.people.single().place)
        store.fail = false
        assertTrue(session.dispatch(ClockEvent.Move("a", Place.HOME)))
        assertEquals(session.state, ClockSession(store).state)
    }
    @Test fun generatedEventsPreserveOwnershipAndLimits() {
        repeat(50) { seed ->
            val random = Random(seed)
            var state = ClockState()
            repeat(150) { step ->
                val id = random.nextInt(12).toString()
                val event = when (random.nextInt(4)) {
                    0 -> ClockEvent.Add(id, "Person $id")
                    1 -> ClockEvent.Move(id, Place.entries.random(random))
                    2 -> ClockEvent.Rename(id, "Renamed $id")
                    else -> ClockEvent.Remove(id)
                }
                val next = reduce(state, event)
                val trace = "seed=$seed step=$step event=$event"
                assertTrue(trace, next.people.size <= MAX_PEOPLE)
                assertEquals(trace, next.people.size, next.people.map { it.id }.distinct().size)
                assertEquals(trace, next.people.size, next.people.map { it.color }.distinct().size)
                assertEquals(trace, state.people.filter { it.id != id }, next.people.filter { it.id != id })
                if (event !is ClockEvent.Add) assertTrue(trace, next.people.all { p -> state.people.any { it.id == p.id } })
                state = next
            }
        }
    }
    @Test fun shortestMotionAndGroupSeparation() {
        assertEquals(370f, nearestAngle(350f, 10f), .001f)
        assertEquals(-10f, nearestAngle(10f, 350f), .001f)
        val angles = (0 until 8).map { handAngle(Place.HOME, it, 8) }
        assertEquals(8, angles.distinct().size)
        assertTrue(angles.all { kotlin.math.abs(it) <= 15.01f })
    }
}
