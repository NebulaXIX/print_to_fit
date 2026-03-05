    /**
     * pdf打印，使用指定打印机
     *
     * @param filePath
     * @param printName
     * @throws Exception
     */
    public static void printPDF(String printId, String filePath, String printName) throws Exception {
        if (!FileUtil.exist(filePath))
            throw new BocRuntimeException(BocPrintLanguageException.PRINT_CODE_E0004, BocPrintLanguageException.PRINT_EMSG_E0004, filePath);
        //获取打印文件
        File file = new File(filePath);
        PDDocument document = PDDocument.load(file);
        try {
            //打印作业
            PrinterJob job = PrinterJob.getPrinterJob();
            job.setJobName(printId);
            PrintService[] printServices = PrinterJob.lookupPrintServices();
            //遍历打印机名称
            boolean flag = false;
            for (PrintService ps : printServices) {
                String name = ps.getName();
                if (printName.equals(name)) {
                    job.setPrintService(ps);
                    flag = true;
                    break;
                }
            }
            if (!flag) {
                throw new BocRuntimeException(BocPrintLanguageException.PRINT_CODE_E0010, BocPrintLanguageException.PRINT_EMSG_E0010);
            }

            final org.apache.pdfbox.rendering.PDFRenderer pdfRenderer = new org.apache.pdfbox.rendering.PDFRenderer(document);
            final int totalPages = document.getNumberOfPages();
            java.awt.print.PageFormat pageFormat = job.defaultPage();

            //按打印机可打印区域（imageable area）自动缩放，避免内容落入不可打印区被裁剪
            job.setPrintable((graphics, format, pageIndex) -> {
                if (pageIndex < 0 || pageIndex >= totalPages) {
                    return java.awt.print.Printable.NO_SUCH_PAGE;
                }

                org.apache.pdfbox.pdmodel.PDPage page = document.getPage(pageIndex);
                org.apache.pdfbox.pdmodel.common.PDRectangle cropBox = page.getCropBox();
                double pageWidth = cropBox.getWidth();
                double pageHeight = cropBox.getHeight();

                int rotation = page.getRotation();
                if (rotation == 90 || rotation == 270) {
                    double temp = pageWidth;
                    pageWidth = pageHeight;
                    pageHeight = temp;
                }

                double imageableWidth = format.getImageableWidth();
                double imageableHeight = format.getImageableHeight();
                if (pageWidth <= 0 || pageHeight <= 0 || imageableWidth <= 0 || imageableHeight <= 0) {
                    return java.awt.print.Printable.NO_SUCH_PAGE;
                }
                double scale = Math.min(imageableWidth / pageWidth, imageableHeight / pageHeight);

                java.awt.Graphics2D g2d = (java.awt.Graphics2D) graphics.create();
                try {
                    g2d.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    g2d.setRenderingHint(java.awt.RenderingHints.KEY_RENDERING, java.awt.RenderingHints.VALUE_RENDER_QUALITY);
                    g2d.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);

                    double x = format.getImageableX() + (imageableWidth - pageWidth * scale) / 2.0d;
                    double y = format.getImageableY() + (imageableHeight - pageHeight * scale) / 2.0d;
                    g2d.translate(x, y);
                    g2d.scale(scale, scale);
                    pdfRenderer.renderPageToGraphics(pageIndex, g2d);
                } finally {
                    g2d.dispose();
                }

                return java.awt.print.Printable.PAGE_EXISTS;
            }, pageFormat);

            //加入打印队列后关闭流
            job.print();
        } finally {
            document.close();
        }
        //打印pdf完成后删除该文件
//        FileUtil.delete(filePath);
        log.info("------------------- >>>>>>> 原 PDF 生成路径 {}", filePath);
    }
