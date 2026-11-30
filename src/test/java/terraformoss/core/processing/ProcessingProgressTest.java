package terraformoss.core.processing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** UT01-UT05: pure progress logic in μMoE (no Minecraft types involved). Regression suite since Phase 2. */
class ProcessingProgressTest {
    private static final long REQUIRED = 32;

    @Test
    void ut01_addsWork() {
        ProcessingProgress progress = new ProcessingProgress();
        assertEquals(1, progress.accept(1, REQUIRED));
        assertEquals(11, progress.accept(11, REQUIRED));
        assertEquals(12, progress.value());
        assertEquals(0.375, ProcessingProgress.ratio(progress.value(), REQUIRED));
    }

    @Test
    void ut02_detectsCompletionExactlyAtRequiredWork() {
        ProcessingProgress progress = new ProcessingProgress();
        progress.accept(31, REQUIRED);
        assertFalse(progress.isComplete(REQUIRED));
        progress.accept(1, REQUIRED);
        assertTrue(progress.isComplete(REQUIRED));
    }

    @Test
    void ut03_rejectsNonPositiveWorkAndRequirement() {
        ProcessingProgress progress = new ProcessingProgress();
        assertEquals(0, progress.accept(0, REQUIRED));
        assertEquals(0, progress.accept(-5, REQUIRED));
        assertEquals(0, progress.accept(Long.MIN_VALUE, REQUIRED));
        assertEquals(0, progress.accept(5, 0));
        assertEquals(0, progress.accept(5, -1));
        assertEquals(0, progress.value());
        progress.set(-10);
        assertEquals(0, progress.value());
    }

    @Test
    void ut04_acceptsOnlyWhatIsMissingAndReturnsTheRest() {
        ProcessingProgress progress = new ProcessingProgress();
        progress.accept(30, REQUIRED);
        assertEquals(2, progress.accept(100, REQUIRED)); // surplus 98 is not accepted (not lost: stays with caller)
        assertEquals(REQUIRED, progress.value());
        assertEquals(0, progress.accept(1, REQUIRED)); // already complete
        assertEquals(Long.MAX_VALUE, new ProcessingProgress().accept(Long.MAX_VALUE, Long.MAX_VALUE)); // no overflow
    }

    @Test
    void ut05_resetClearsProgress() {
        ProcessingProgress progress = new ProcessingProgress();
        progress.accept(20, REQUIRED);
        progress.reset();
        assertEquals(0, progress.value());
        assertFalse(progress.isComplete(REQUIRED));
        assertEquals(0.0, ProcessingProgress.ratio(progress.value(), REQUIRED));
    }
}
