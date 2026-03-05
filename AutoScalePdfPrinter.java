import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.IOException;
import java.nio.file.Path;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.rendering.PDFRenderer;

/**
 * 打印 PDF 时自动缩放到打印机可打印区域（imageable area）的示例。
 *
 * 依赖（Maven）:
 *   org.apache.pdfbox:pdfbox:3.x
 */
public final class AutoScalePdfPrinter {

    private AutoScalePdfPrinter() {
    }

    public static void printPdfFitToPrintableArea(Path pdfPath, boolean showPrintDialog)
            throws IOException, PrinterException {
        try (PDDocument document = PDDocument.load(pdfPath.toFile())) {
            PDFRenderer renderer = new PDFRenderer(document);
            PrinterJob printerJob = PrinterJob.getPrinterJob();

            printerJob.setPrintable(new Printable() {
                @Override
                public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) throws PrinterException {
                    if (pageIndex >= document.getNumberOfPages()) {
                        return NO_SUCH_PAGE;
                    }

                    Graphics2D g2d = (Graphics2D) graphics.create();
                    try {
                        PDPage page = document.getPage(pageIndex);
                        PDRectangle cropBox = page.getCropBox();

                        float pageWidth = cropBox.getWidth();
                        float pageHeight = cropBox.getHeight();
                        int rotation = page.getRotation();
                        boolean rotated = rotation == 90 || rotation == 270;

                        float effectiveWidth = rotated ? pageHeight : pageWidth;
                        float effectiveHeight = rotated ? pageWidth : pageHeight;

                        // 关键点：按打印机可打印区域（imageable）做等比缩放，避免落入不可打印边距。
                        double scaleX = pageFormat.getImageableWidth() / effectiveWidth;
                        double scaleY = pageFormat.getImageableHeight() / effectiveHeight;
                        float scale = (float) Math.min(scaleX, scaleY);

                        double contentWidth = effectiveWidth * scale;
                        double contentHeight = effectiveHeight * scale;

                        double x = pageFormat.getImageableX()
                                + (pageFormat.getImageableWidth() - contentWidth) / 2.0;
                        double y = pageFormat.getImageableY()
                                + (pageFormat.getImageableHeight() - contentHeight) / 2.0;

                        g2d.translate(x, y);
                        renderer.renderPageToGraphics(pageIndex, g2d, scale);
                        return PAGE_EXISTS;
                    } catch (IOException ex) {
                        throw new PrinterException("渲染 PDF 页面失败: " + ex.getMessage());
                    } finally {
                        g2d.dispose();
                    }
                }
            });

            if (!showPrintDialog || printerJob.printDialog()) {
                printerJob.print();
            }
        }
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("用法: java AutoScalePdfPrinter <pdf文件路径>");
            System.exit(1);
        }

        try {
            printPdfFitToPrintableArea(Path.of(args[0]), true);
            System.out.println("打印任务已提交。");
        } catch (IOException | PrinterException ex) {
            System.err.println("打印失败: " + ex.getMessage());
            System.exit(2);
        }
    }
}
