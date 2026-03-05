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
            document.close();
            throw new BocRuntimeException(BocPrintLanguageException.PRINT_CODE_E0010, BocPrintLanguageException.PRINT_EMSG_E0010);
        }
        job.setPageable(new PDFPageable(document));
        //加入打印队列后关闭流
        job.print();
        document.close();
        //打印pdf完成后删除该文件
//        FileUtil.delete(filePath);
        log.info("------------------- >>>>>>> 原 PDF 生成路径 {}", filePath);
    }
