package com.peeknact.app

import com.peeknact.app.data.ActionId
import com.peeknact.app.data.EntityDetector
import com.peeknact.app.data.EntityType
import com.peeknact.app.data.ItemState
import com.peeknact.app.data.PeekRepository
import com.peeknact.app.data.Scenarios
import com.peeknact.app.study.LatinSquare
import com.peeknact.app.study.StudyCondition
import com.peeknact.app.study.StudyLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    @Test fun detectsEntities() {
        val e = EntityDetector.detect("Review is Friday 3 pm in Room 204 at 221 Baker St. Code 482913, link meet.google.com/abc-def, track 1Z999AA10123456784")
        val types = e.map { it.type }.toSet()
        assertTrue(e.toString(), EntityType.DATE_TIME in types)
        assertTrue(e.toString(), EntityType.ADDRESS in types)
        assertTrue(e.toString(), EntityType.LINK in types || EntityType.CODE in types)
        assertEquals("Friday 3 pm", e.first { it.type == EntityType.DATE_TIME }.text)
    }

    @Test fun demoChipsAreSensible() {
        Scenarios.demo().forEach { println("${it.id}: " + EntityDetector.detect(it.fullText)) }
        val cal = Scenarios.demo().first { it.id == "d5" }
        assertTrue(EntityDetector.detect(cal.fullText).any { it.type == EntityType.LINK })
        val mom = Scenarios.demo().first { it.id == "d7" }
        assertTrue(EntityDetector.detect(mom.fullText).any { it.type == EntityType.CODE && it.text == "482913" })
    }

    @Test fun performAndUndo() {
        PeekRepository.resetDemo()
        val rec = PeekRepository.perform("d1", ActionId.ARCHIVE)!!
        assertEquals(ItemState.HANDLED, PeekRepository.get("d1")!!.state)
        PeekRepository.undo(rec)
        assertEquals(ItemState.ACTIVE, PeekRepository.get("d1")!!.state)
        PeekRepository.perform("d1", ActionId.STAR)
        assertTrue(PeekRepository.get("d1")!!.starred)
        assertEquals(ItemState.ACTIVE, PeekRepository.get("d1")!!.state)
        PeekRepository.perform("d2", ActionId.REPLY, "yes!")
        assertEquals("yes!", PeekRepository.get("d2")!!.thread.last().text)
    }

    @Test fun latinSquareIsBalanced() {
        val rows = (1..4).map { LatinSquare.order(it) }
        rows.forEach { assertEquals(4, it.toSet().size) }
        (0 until 4).forEach { pos -> assertEquals(4, rows.map { it[pos] }.toSet().size) }
        // Williams: every ordered pair of neighbours appears exactly once
        val pairs = rows.flatMap { r -> r.zipWithNext() }
        assertEquals(pairs.size, pairs.toSet().size)
    }

    @Test fun taskSetsAreEquivalent() {
        Scenarios.taskSets.forEach { set ->
            assertEquals(10, set.size)
            assertEquals(2, set.count { it.trap })
            assertTrue(set.all { it.expected.isNotEmpty() })
        }
    }

    @Test fun trialScoring() {
        StudyLog.begin(1)
        assertEquals(StudyCondition.TAP_TO_OPEN, StudyLog.session.value!!.condition)
        StudyLog.startTrial()
        val set = PeekRepository.items.value
        set.forEach { PeekRepository.perform(it.id, it.expected.first(), "ok") }
        // Get one trap wrong
        val trap = set.first { it.trap && it.category == com.peeknact.app.data.AppCategory.MAIL }
        PeekRepository.perform(trap.id, ActionId.ARCHIVE)
        val r = StudyLog.finishTrial()!!
        assertEquals(9, r.correct)
        assertEquals(1, r.trapsCorrect)
        assertEquals(2, r.trapsTotal)
        assertFalse(StudyLog.isRunning)
    }
}
