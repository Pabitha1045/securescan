
package com.securescan.securescan.scanner;

import com.fasterxml.jackson.annotation.JsonProperty;

public class OsvRequest {

    @JsonProperty("package")
    private PackageInfo packageInfo;

    private String version;

    public OsvRequest() {
    }

    public OsvRequest(String name, String ecosystem, String version) {
        this.packageInfo = new PackageInfo(name, ecosystem);
        this.version = version;
    }

    public PackageInfo getPackageInfo() {
        return packageInfo;
    }

    public void setPackageInfo(PackageInfo packageInfo) {
        this.packageInfo = packageInfo;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public static class PackageInfo {

        private String name;
        private String ecosystem;

        public PackageInfo() {
        }

        public PackageInfo(String name, String ecosystem) {
            this.name = name;
            this.ecosystem = ecosystem;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getEcosystem() {
            return ecosystem;
        }

        public void setEcosystem(String ecosystem) {
            this.ecosystem = ecosystem;
        }
    }
}
