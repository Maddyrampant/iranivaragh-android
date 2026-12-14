package ir.iraniyaragh.feature.account

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.InvoiceDetail
import ir.iraniyaragh.core.model.InvoicePdfArtifact
import ir.iraniyaragh.core.model.InvoicePdfView
import ir.iraniyaragh.core.model.InvoiceRepository
import ir.iraniyaragh.core.model.InvoiceSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InvoicesViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `request and download waits for ready pdf then exposes artifact`() = runTest(dispatcher) {
        val repository = FakeInvoiceRepository(
            request = AppResult.Success(InvoicePdfView("inv-1", "PENDING", null, null, false)),
            statuses = mutableListOf(
                AppResult.Success(InvoicePdfView("inv-1", "PENDING", null, null, false)),
                AppResult.Success(InvoicePdfView("inv-1", "READY", "sha", 10, false)),
            ),
            download = AppResult.Success(InvoicePdfArtifact("inv-1", "iranyaragh-invoice-INV-1.pdf", byteArrayOf(1, 2, 3), 3, "sha")),
        )
        val viewModel = InvoicesViewModel(repository)

        viewModel.requestAndDownloadPdf("inv-1", "INV-1")
        advanceUntilIdle()

        assertEquals(false, viewModel.state.value.isActing)
        assertEquals(false, viewModel.state.value.isDownloadingPdf)
        assertEquals("READY", viewModel.state.value.pdf?.status)
        assertEquals("iranyaragh-invoice-INV-1.pdf", viewModel.state.value.pdfArtifact?.fileName)
        assertEquals(true, viewModel.state.value.pdfMessage != null)
        assertEquals(2, repository.statusCalls)
    }

    @Test
    fun `request and download surfaces not ready message when polling never becomes ready`() = runTest(dispatcher) {
        val repository = FakeInvoiceRepository(
            request = AppResult.Success(InvoicePdfView("inv-1", "PENDING", null, null, false)),
            statuses = MutableList(45) { AppResult.Success(InvoicePdfView("inv-1", "PENDING", null, null, false)) },
            download = AppResult.Success(InvoicePdfArtifact("inv-1", "x.pdf", byteArrayOf(1), 1, null)),
        )
        val viewModel = InvoicesViewModel(repository)

        viewModel.requestAndDownloadPdf("inv-1", "INV-1")
        advanceUntilIdle()

        assertNull(viewModel.state.value.pdfArtifact)
        assertEquals(true, viewModel.state.value.pdfMessage != null)
        assertEquals(0, repository.downloadCalls)
    }

    @Test
    fun `download failure surfaces error`() = runTest(dispatcher) {
        val repository = FakeInvoiceRepository(
            request = AppResult.Success(InvoicePdfView("inv-1", "READY", "sha", 10, false)),
            statuses = mutableListOf(),
            download = AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "INVOICE_PDF_DIGEST_MISMATCH")),
        )
        val viewModel = InvoicesViewModel(repository)

        viewModel.requestAndDownloadPdf("inv-1", "INV-1")
        advanceUntilIdle()

        assertEquals("INVOICE_PDF_DIGEST_MISMATCH", viewModel.state.value.error?.code)
        assertNull(viewModel.state.value.pdfArtifact)
    }

    private class FakeInvoiceRepository(
        private val request: AppResult<InvoicePdfView>,
        private val statuses: MutableList<AppResult<InvoicePdfView>>,
        private val download: AppResult<InvoicePdfArtifact>,
    ) : InvoiceRepository {
        var statusCalls = 0
        var downloadCalls = 0

        override suspend fun list(offset: Int, limit: Int): AppResult<List<InvoiceSummary>> = AppResult.Success(emptyList())

        override suspend fun detail(id: String): AppResult<InvoiceDetail> = AppResult.Failure(AppError(AppErrorKind.UNKNOWN, code = "UNUSED"))

        override suspend fun requestPdf(id: String): AppResult<InvoicePdfView> = request

        override suspend fun pdfStatus(id: String): AppResult<InvoicePdfView> {
            statusCalls += 1
            return if (statuses.isEmpty()) request else statuses.removeAt(0)
        }

        override suspend fun downloadPdf(id: String, fallbackNumber: String): AppResult<InvoicePdfArtifact> {
            downloadCalls += 1
            return download
        }
    }
}
