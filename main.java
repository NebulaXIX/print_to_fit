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
        PDDocument document = null;
        try {
            document = PDDocument.load(file);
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

            // 使用可打印区域自动缩放，避免被打印机不可打印边距裁切
            java.awt.print.PageFormat pageFormat = job.validatePage(job.defaultPage());
            java.awt.print.Book book = new java.awt.print.Book();
            book.append(
                    new org.apache.pdfbox.printing.PDFPrintable(
                            document,
                            org.apache.pdfbox.printing.Scaling.SCALE_TO_FIT
                    ),
                    pageFormat,
                    document.getNumberOfPages()
            );
            job.setPageable(book);

            //加入打印队列后关闭流
            job.print();
        } finally {
            if (document != null) {
                document.close();
            }
        }
        //打印pdf完成后删除该文件
//        FileUtil.delete(filePath);
        log.info("------------------- >>>>>>> 原 PDF 生成路径 {}", filePath);
    }
