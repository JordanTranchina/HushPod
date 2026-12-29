package app.hushpod.ui.route.oobe

import app.hushpod.automute.engine.WorkerMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OobeStateMachineTest {

    @Test
    fun `visibleSteps uses unified 4-step flow without SCANNER for all modes`() {
        val onDeviceSteps = OobeStepNavigator.visibleSteps(OobeAiMode.ON_DEVICE)
        assertEquals(4, onDeviceSteps.size)
        assertFalse(OobeStep.MODEL_DOWNLOAD in onDeviceSteps)
        assertEquals(OobeStep.PODCAST_AND_PERMISSIONS, onDeviceSteps.last())
        assertFalse(OobeStep.SCANNER in onDeviceSteps)

        val defaultSteps = OobeStepNavigator.visibleSteps(null)
        assertEquals(onDeviceSteps, defaultSteps)

        val cloudSteps = OobeStepNavigator.visibleSteps(OobeAiMode.HUSHCAST_CLOUD)
        assertEquals(4, cloudSteps.size)
        assertFalse(OobeStep.MODEL_DOWNLOAD in cloudSteps)
        assertEquals(OobeStep.PODCAST_AND_PERMISSIONS, cloudSteps.last())
        assertFalse(OobeStep.SCANNER in cloudSteps)

        val ownComputerSteps = OobeStepNavigator.visibleSteps(OobeAiMode.OWN_COMPUTER)
        assertEquals(4, ownComputerSteps.size)
        assertFalse(OobeStep.MODEL_DOWNLOAD in ownComputerSteps)
        assertEquals(OobeStep.PODCAST_AND_PERMISSIONS, ownComputerSteps.last())
        assertFalse(OobeStep.SCANNER in ownComputerSteps)
    }

    @Test
    fun `nextStep and previousStep traverse the ON_DEVICE path`() {
        val mode = OobeAiMode.ON_DEVICE
        assertEquals(OobeStep.AI_MODE, OobeStepNavigator.nextStep(OobeStep.WELCOME, mode))
        assertEquals(OobeStep.CONTENT_FILTERS, OobeStepNavigator.nextStep(OobeStep.AI_MODE, mode))
        assertEquals(OobeStep.PODCAST_AND_PERMISSIONS, OobeStepNavigator.nextStep(OobeStep.CONTENT_FILTERS, mode))
        assertNull(OobeStepNavigator.nextStep(OobeStep.PODCAST_AND_PERMISSIONS, mode))

        assertNull(OobeStepNavigator.previousStep(OobeStep.WELCOME, mode))
        assertEquals(OobeStep.WELCOME, OobeStepNavigator.previousStep(OobeStep.AI_MODE, mode))
        assertEquals(OobeStep.AI_MODE, OobeStepNavigator.previousStep(OobeStep.CONTENT_FILTERS, mode))
        assertEquals(OobeStep.CONTENT_FILTERS, OobeStepNavigator.previousStep(OobeStep.PODCAST_AND_PERMISSIONS, mode))
    }

    @Test
    fun `nextStep skips MODEL_DOWNLOAD for HUSHCAST_CLOUD and OWN_COMPUTER`() {
        assertEquals(
            OobeStep.CONTENT_FILTERS,
            OobeStepNavigator.nextStep(OobeStep.AI_MODE, OobeAiMode.HUSHCAST_CLOUD)
        )
        assertEquals(
            OobeStep.CONTENT_FILTERS,
            OobeStepNavigator.nextStep(OobeStep.AI_MODE, OobeAiMode.OWN_COMPUTER)
        )
        assertEquals(
            OobeStep.AI_MODE,
            OobeStepNavigator.previousStep(OobeStep.CONTENT_FILTERS, OobeAiMode.HUSHCAST_CLOUD)
        )
    }

    @Test
    fun `progressFraction scales from first to fourth step`() {
        val mode = OobeAiMode.HUSHCAST_CLOUD
        assertEquals(0.25f, OobeStepNavigator.progressFraction(OobeStep.WELCOME, mode), 0.001f)
        assertEquals(0.50f, OobeStepNavigator.progressFraction(OobeStep.AI_MODE, mode), 0.001f)
        assertEquals(0.75f, OobeStepNavigator.progressFraction(OobeStep.CONTENT_FILTERS, mode), 0.001f)
        assertEquals(1.00f, OobeStepNavigator.progressFraction(OobeStep.PODCAST_AND_PERMISSIONS, mode), 0.001f)
    }

    @Test
    fun `canProceed enforces AI mode selection, worker verification, and skippable SCANNER step`() {
        assertTrue(OobeStepNavigator.canProceed(OobeStateSnapshot(currentStep = OobeStep.WELCOME)))
        assertTrue(OobeStepNavigator.canProceed(OobeStateSnapshot(currentStep = OobeStep.SCANNER)))

        assertFalse(
            OobeStepNavigator.canProceed(
                OobeStateSnapshot(currentStep = OobeStep.AI_MODE, selectedAiMode = null)
            )
        )
        assertTrue(
            OobeStepNavigator.canProceed(
                OobeStateSnapshot(currentStep = OobeStep.AI_MODE, selectedAiMode = OobeAiMode.ON_DEVICE)
            )
        )
        assertTrue(
            OobeStepNavigator.canProceed(
                OobeStateSnapshot(currentStep = OobeStep.AI_MODE, selectedAiMode = OobeAiMode.HUSHCAST_CLOUD)
            )
        )
        assertFalse(
            OobeStepNavigator.canProceed(
                OobeStateSnapshot(
                    currentStep = OobeStep.AI_MODE,
                    selectedAiMode = OobeAiMode.OWN_COMPUTER,
                    workerUrl = "http://192.168.1.10:8765",
                    workerVerified = false
                )
            )
        )
        assertTrue(
            OobeStepNavigator.canProceed(
                OobeStateSnapshot(
                    currentStep = OobeStep.AI_MODE,
                    selectedAiMode = OobeAiMode.OWN_COMPUTER,
                    workerUrl = "http://192.168.1.10:8765",
                    workerVerified = true
                )
            )
        )
    }

    @Test
    fun `canProceed on MODEL_DOWNLOAD requires modelsReady or modelDownloadSkipped`() {
        assertFalse(
            OobeStepNavigator.canProceed(
                OobeStateSnapshot(
                    currentStep = OobeStep.MODEL_DOWNLOAD,
                    modelsReady = false,
                    modelDownloadSkipped = false
                )
            )
        )
        assertTrue(
            OobeStepNavigator.canProceed(
                OobeStateSnapshot(
                    currentStep = OobeStep.MODEL_DOWNLOAD,
                    modelsReady = true,
                    modelDownloadSkipped = false
                )
            )
        )
        assertTrue(
            OobeStepNavigator.canProceed(
                OobeStateSnapshot(
                    currentStep = OobeStep.MODEL_DOWNLOAD,
                    modelsReady = false,
                    modelDownloadSkipped = true
                )
            )
        )
    }

    @Test
    fun `a download running in the background lets the user go on`() {
        assertTrue(
            OobeStepNavigator.canProceed(
                OobeStateSnapshot(
                    currentStep = OobeStep.MODEL_DOWNLOAD,
                    modelsReady = false,
                    modelDownloadSkipped = false,
                    modelDownloadQueued = true
                )
            )
        )
    }

    @Test
    fun `initialAiMode starts from what the user already has`() {
        assertEquals(
            OobeAiMode.OWN_COMPUTER,
            OobeStepNavigator.initialAiMode(WorkerMode.SELF_HOSTED, selfHostedUrlSet = true, modelsReady = false, cloudOffered = false)
        )
        assertEquals(
            OobeAiMode.ON_DEVICE,
            OobeStepNavigator.initialAiMode(WorkerMode.OFF, selfHostedUrlSet = false, modelsReady = true, cloudOffered = false)
        )
        assertNull(OobeStepNavigator.initialAiMode(WorkerMode.OFF, selfHostedUrlSet = false, modelsReady = false, cloudOffered = true))
        assertNull(OobeStepNavigator.initialAiMode(WorkerMode.HUSHCAST_CLOUD, selfHostedUrlSet = false, modelsReady = false, cloudOffered = false))
        assertEquals(
            OobeAiMode.HUSHCAST_CLOUD,
            OobeStepNavigator.initialAiMode(WorkerMode.HUSHCAST_CLOUD, selfHostedUrlSet = false, modelsReady = false, cloudOffered = true)
        )
    }

    @Test
    fun `each wizard choice maps to one processing mode`() {
        assertEquals(WorkerMode.OFF, OobeStepNavigator.workerModeFor(OobeAiMode.ON_DEVICE))
        assertEquals(WorkerMode.SELF_HOSTED, OobeStepNavigator.workerModeFor(OobeAiMode.OWN_COMPUTER))
        assertEquals(WorkerMode.HUSHCAST_CLOUD, OobeStepNavigator.workerModeFor(OobeAiMode.HUSHCAST_CLOUD))
    }

    @Test
    fun `stepNumber counts only the visible steps`() {
        assertEquals(1, OobeStepNavigator.stepNumber(OobeStep.WELCOME, OobeAiMode.ON_DEVICE))
        assertEquals(3, OobeStepNavigator.stepNumber(OobeStep.CONTENT_FILTERS, OobeAiMode.ON_DEVICE))
        assertEquals(4, OobeStepNavigator.stepNumber(OobeStep.PODCAST_AND_PERMISSIONS, OobeAiMode.OWN_COMPUTER))
    }
}
