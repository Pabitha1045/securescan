
package com.securescan.securescan.scanner;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class OsvResponse {

    private List<Vulnerability> vulns;

    public List<Vulnerability> getVulns() {
        return vulns;
    }

    public void setVulns(List<Vulnerability> vulns) {
        this.vulns = vulns;
    }

    // Vulnerability details
    public static class Vulnerability {

        private String id;
        private String summary;
        private String details;
        private String modified;

        private List<String> aliases;
        private List<Severity> severity;
        private List<Affected> affected;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getSummary() {
            return summary;
        }

        public void setSummary(String summary) {
            this.summary = summary;
        }

        public String getDetails() {
            return details;
        }

        public void setDetails(String details) {
            this.details = details;
        }

        public String getModified() {
            return modified;
        }

        public void setModified(String modified) {
            this.modified = modified;
        }

        public List<String> getAliases() {
            return aliases;
        }

        public void setAliases(List<String> aliases) {
            this.aliases = aliases;
        }

        public List<Severity> getSeverity() {
            return severity;
        }

        public void setSeverity(List<Severity> severity) {
            this.severity = severity;
        }

        public List<Affected> getAffected() {
            return affected;
        }

        public void setAffected(List<Affected> affected) {
            this.affected = affected;
        }
    }

    // CVSS severity information
    public static class Severity {

        private String type;
        private String score;

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public String getScore() {
            return score;
        }

        public void setScore(String score) {
            this.score = score;
        }
    }

    // Affected package information
    public static class Affected {

        @JsonProperty("package")
        private PackageInfo packageInfo;

        private List<Range> ranges;
        private List<String> versions;

        public PackageInfo getPackageInfo() {
            return packageInfo;
        }

        public void setPackageInfo(PackageInfo packageInfo) {
            this.packageInfo = packageInfo;
        }

        public List<Range> getRanges() {
            return ranges;
        }

        public void setRanges(List<Range> ranges) {
            this.ranges = ranges;
        }

        public List<String> getVersions() {
            return versions;
        }

        public void setVersions(List<String> versions) {
            this.versions = versions;
        }
    }

    // Package name and ecosystem
    public static class PackageInfo {

        private String name;
        private String ecosystem;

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

    // Affected version ranges
    public static class Range {

        private String type;
        private List<Event> events;

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public List<Event> getEvents() {
            return events;
        }

        public void setEvents(List<Event> events) {
            this.events = events;
        }
    }

    // Introduced and fixed version events
    public static class Event {

        private String introduced;
        private String fixed;
        private String lastAffected;

        public String getIntroduced() {
            return introduced;
        }

        public void setIntroduced(String introduced) {
            this.introduced = introduced;
        }

        public String getFixed() {
            return fixed;
        }

        public void setFixed(String fixed) {
            this.fixed = fixed;
        }

        @JsonProperty("last_affected")
        public String getLastAffected() {
            return lastAffected;
        }

        @JsonProperty("last_affected")
        public void setLastAffected(String lastAffected) {
            this.lastAffected = lastAffected;
        }
    }
}
