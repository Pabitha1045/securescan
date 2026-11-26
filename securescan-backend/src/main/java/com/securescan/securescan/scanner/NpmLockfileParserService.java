
package com.securescan.securescan.scanner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Service
public class NpmLockfileParserService {

    // Create ObjectMapper directly instead of injecting a Spring bean
    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<ParsedDependency> parsePackageLock(String content) {

        List<ParsedDependency> dependencies = new ArrayList<>();

        try {
            JsonNode root = objectMapper.readTree(content);
            JsonNode packages = root.path("packages");

            if (!packages.isObject()) {
                throw new RuntimeException(
                    "Invalid package-lock.json: packages section not found"
                );
            }

            Iterator<Map.Entry<String, JsonNode>> fields =
                    packages.fields();

            while (fields.hasNext()) {

                Map.Entry<String, JsonNode> entry = fields.next();

                String packagePath = entry.getKey();
                JsonNode packageDetails = entry.getValue();

                if (packagePath.isEmpty()) {
                    continue;
                }

                String marker = "node_modules/";
                int index = packagePath.lastIndexOf(marker);

                if (index == -1) {
                    continue;
                }

                String packageName =
                        packagePath.substring(index + marker.length());

                if (packageName.startsWith("@")) {
                    String[] parts = packageName.split("/", 3);

                    if (parts.length >= 2) {
                        packageName = parts[0] + "/" + parts[1];
                    }
                } else {
                    packageName = packageName.split("/", 2)[0];
                }

                String version =
                        packageDetails.path("version").asText("");

                if (version.isBlank()) {
                    continue;
                }

                ParsedDependency dependency = new ParsedDependency();

                dependency.setPackageName(packageName);
                dependency.setVersion(version);
                dependency.setVersionOperator("=");
                dependency.setExactVersion(true);

                dependencies.add(dependency);
            }

        } catch (Exception exception) {
            throw new RuntimeException(
                "Failed to parse package-lock.json: "
                + exception.getMessage(),
                exception
            );
        }

        return dependencies;
    }
}
