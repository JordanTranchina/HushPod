package app.hushpod.automute.engine

import app.hushpod.automute.engine.DownloadAnalysisMethod.AUTO
import app.hushpod.automute.engine.DownloadAnalysisMethod.ON_DEVICE
import app.hushpod.automute.engine.DownloadAnalysisMethod.SKIP_ANALYSIS
import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadAnalysisMethodTest {
    private fun method(
        requested: DownloadAnalysisMethod? = null,
        setting: DownloadAnalysisMethod = AUTO,
        auto: Boolean = false,
        reprocess: Boolean = false
    ) = DownloadAnalysisMethod.forDownload(requested, setting, auto, reprocess)

    @Test
    fun switchedOff_skipsAutomaticAndManualDownloads() {
        assertEquals(SKIP_ANALYSIS, method(setting = SKIP_ANALYSIS, auto = true))
        assertEquals(SKIP_ANALYSIS, method(setting = SKIP_ANALYSIS, auto = false))
    }

    @Test
    fun switchedOn_processesEveryDownload() {
        assertEquals(ON_DEVICE, method(setting = ON_DEVICE, auto = true))
        assertEquals(AUTO, method(setting = ON_DEVICE, auto = false))
        assertEquals(AUTO, method(setting = AUTO, auto = true))
    }

    @Test
    fun explicitChoiceAndReprocessIgnoreTheSwitch() {
        assertEquals(ON_DEVICE, method(requested = ON_DEVICE, setting = SKIP_ANALYSIS))
        assertEquals(SKIP_ANALYSIS, method(requested = SKIP_ANALYSIS, setting = AUTO))
        assertEquals(AUTO, method(setting = SKIP_ANALYSIS, reprocess = true))
    }
}
