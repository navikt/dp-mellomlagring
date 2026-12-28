package no.nav.dagpenger.mellomlagring.pdf

import no.nav.dagpenger.io.Detect.isJpeg
import no.nav.dagpenger.io.Detect.isPdf
import no.nav.dagpenger.io.Detect.isPng
import no.nav.dagpenger.pdf.ImageConverter
import no.nav.dagpenger.pdf.ImageScaler
import no.nav.dagpenger.pdf.InvalidPDFDocument
import no.nav.dagpenger.pdf.PDFDocument
import java.awt.Dimension
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

internal object ImageProcessor {
    // Parsede dokumenter, sammenslått dokument og resultat ligger i minnet samtidig, og flere
    // bundlinger kan kjøre parallelt. Budsjettet utledes derfor av heapen JVM-en faktisk har fått.
    private const val HEAP_ANDEL_PER_BUNDLE = 8
    private val MAKS_INPUT_BYTES = Runtime.getRuntime().maxMemory() / HEAP_ANDEL_PER_BUNDLE

    fun bundle(
        filer: List<ByteArray>,
        maksInputBytes: Long = MAKS_INPUT_BYTES,
    ): ByteArray {
        val totalt = filer.sumOf { it.size.toLong() }
        require(totalt <= maksInputBytes) {
            "Vedleggene er for store til å bundles samlet ($totalt bytes, maks $maksInputBytes)"
        }
        val dokumenter = mutableListOf<PDFDocument>()
        return try {
            filer.mapTo(dokumenter) { it.tilPdf() }
            PDFDocument.mergeAll(dokumenter).use { pdf ->
                ByteArrayOutputStream().use { os ->
                    pdf.save(os)
                    os.toByteArray()
                }
            }
        } finally {
            dokumenter.forEach { it.close() }
        }
    }

    private fun ByteArray.tilPdf(): PDFDocument =
        when {
            this.isJpeg() -> PDFDocument.load(scaleImage(this, "jpeg"))
            this.isPng() -> PDFDocument.load(scaleImage(this, "png"))
            this.isPdf() -> PDFDocument.load(this)
            else -> throw IllegalArgumentException("ukjent format")
        }.also {
            if (it is InvalidPDFDocument) {
                val feil = it.message()
                it.close()
                throw IllegalArgumentException("Ugyldig PDF: $feil")
            }
        }

    private fun scaleImage(
        it: ByteArray,
        format: String,
    ): ByteArray =
        ByteArrayOutputStream().use { os ->
            ImageIO.write(
                ImageScaler.scale(
                    it,
                    Dimension(1140, 1654),
                    ImageScaler.ScaleMode.SCALE_TO_FIT_INSIDE_BOX,
                ),
                format,
                os,
            )
            ImageConverter.toPDF(os.toByteArray())
        }
}
