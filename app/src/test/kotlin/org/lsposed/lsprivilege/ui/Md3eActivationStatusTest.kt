package org.lsposed.lsprivilege.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import org.lsposed.lsprivilege.R
import org.lsposed.lsprivilege.domain.model.ShizukuStatus

class Md3eActivationStatusTest {
    @Test
    fun readyKernelAndProfileOpensParameters() {
        val status = md3eActivationStatus(
            LSPrivilegeUiState(
                kernelSupported = true,
                executionHasProfile = true,
            ),
        )

        assertEquals(Md3eActivationTone.READY, status.tone)
        assertEquals(R.string.kernel_supported, status.titleRes)
        assertEquals(R.string.kernel_profile_ready, status.summaryRes)
        assertEquals(Md3eActivationAction.OPEN_PARAMETERS, status.action)
    }

    @Test
    fun readyKernelWithShizukuReportsReadySummary() {
        val status = md3eActivationStatus(
            LSPrivilegeUiState(
                kernelSupported = true,
                executionHasProfile = true,
                shizukuEnabled = true,
                shizukuStatus = ShizukuStatus.READY,
            ),
        )

        assertEquals(Md3eActivationTone.READY, status.tone)
        assertEquals(R.string.kernel_profile_ready_shizuku, status.summaryRes)
    }

    @Test
    fun unsupportedKernelIsMissing() {
        val status = md3eActivationStatus(LSPrivilegeUiState())

        assertEquals(Md3eActivationTone.MISSING, status.tone)
        assertEquals(R.string.kernel_unsupported, status.titleRes)
        assertEquals(R.string.kernel_unsupported_summary, status.summaryRes)
        assertEquals(Md3eActivationAction.OPEN_PARAMETERS, status.action)
    }

    @Test
    fun missingProfileIsMissing() {
        val status = md3eActivationStatus(
            LSPrivilegeUiState(
                kernelSupported = true,
                executionHasProfile = false,
            ),
        )

        assertEquals(Md3eActivationTone.MISSING, status.tone)
        assertEquals(R.string.kernel_profile_required, status.titleRes)
        assertEquals(R.string.kernel_profile_required_summary, status.summaryRes)
    }

    @Test
    fun invalidProfileIsActionRequired() {
        val status = md3eActivationStatus(
            LSPrivilegeUiState(
                kernelSupported = true,
                executionHasProfile = true,
                profileInvalidPaths = setOf("execution.cpu_pair.primary"),
            ),
        )

        assertEquals(Md3eActivationTone.ACTION_REQUIRED, status.tone)
        assertEquals(R.string.kernel_profile_invalid, status.titleRes)
        assertEquals(R.string.kernel_profile_invalid_summary, status.summaryRes)
        assertEquals(Md3eActivationAction.OPEN_PARAMETERS, status.action)
    }

    @Test
    fun pendingShizukuPermissionUsesStatusClick() {
        val status = md3eActivationStatus(
            LSPrivilegeUiState(
                kernelSupported = true,
                executionHasProfile = true,
                shizukuEnabled = true,
                shizukuStatus = ShizukuStatus.PERMISSION_REQUIRED,
            ),
        )

        assertEquals(Md3eActivationTone.ACTION_REQUIRED, status.tone)
        assertEquals(R.string.shizuku_label, status.titleRes)
        assertEquals(R.string.shizuku_status_permission_required, status.summaryRes)
        assertEquals(Md3eActivationAction.STATUS_CLICK, status.action)
    }

    @Test
    fun stoppedShizukuUsesStatusClick() {
        val status = md3eActivationStatus(
            LSPrivilegeUiState(
                kernelSupported = true,
                executionHasProfile = true,
                shizukuEnabled = true,
                shizukuStatus = ShizukuStatus.NOT_RUNNING,
            ),
        )

        assertEquals(R.string.shizuku_status_not_running, status.summaryRes)
        assertEquals(Md3eActivationAction.STATUS_CLICK, status.action)
    }
}