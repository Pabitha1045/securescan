
package com.securescan.securescan.scanner;

public class DependencyFile {

    private String fileName;
    private String filePath;
    private String ecosystem;

    public DependencyFile() {
    }

    public DependencyFile(String fileName, String filePath, String ecosystem) {
        this.fileName = fileName;
        this.filePath = filePath;
        this.ecosystem = ecosystem;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getEcosystem() {
        return ecosystem;
    }

    public void setEcosystem(String ecosystem) {
        this.ecosystem = ecosystem;
    }
}
