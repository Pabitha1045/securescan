
package com.securescan.securescan.scanner;

public class ParsedDependency {

    private String packageName;
    private String version;
    private String versionOperator;
    private boolean exactVersion;

    public ParsedDependency() {
    }

    public ParsedDependency(
            String packageName,
            String version,
            String versionOperator,
            boolean exactVersion) {

        this.packageName = packageName;
        this.version = version;
        this.versionOperator = versionOperator;
        this.exactVersion = exactVersion;
    }

    public String getPackageName() {
        return packageName;
    }

    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getVersionOperator() {
        return versionOperator;
    }

    public void setVersionOperator(String versionOperator) {
        this.versionOperator = versionOperator;
    }

    public boolean isExactVersion() {
        return exactVersion;
    }

    public void setExactVersion(boolean exactVersion) {
        this.exactVersion = exactVersion;
    }
}
