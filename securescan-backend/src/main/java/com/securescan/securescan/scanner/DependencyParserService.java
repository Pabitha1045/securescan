
package com.securescan.securescan.scanner;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DependencyParserService {

    private static final Pattern DEPENDENCY_PATTERN =
            Pattern.compile(
                    "^([A-Za-z0-9_.-]+)\\s*(===|==|~=|!=|>=|<=|>|<)?\\s*(.*?)$"
            );

    public List<ParsedDependency> parseRequirementsTxt(String content) {

        List<ParsedDependency> dependencies = new ArrayList<>();

        if (content == null || content.isBlank()) {
            return dependencies;
        }

        String[] lines = content.split("\\r?\\n");

        for (String line : lines) {

            line = line.trim();

            // Ignore empty lines and comments
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            // Ignore pip options and included requirement files for now
            if (line.startsWith("-")) {
                continue;
            }

            // Remove inline comments
            int commentIndex = line.indexOf(" #");

            if (commentIndex != -1) {
                line = line.substring(0, commentIndex).trim();
            }

            Matcher matcher = DEPENDENCY_PATTERN.matcher(line);

            if (!matcher.matches()) {
                continue;
            }

            String packageName = matcher.group(1);
            String operator = matcher.group(2);
            String version = matcher.group(3);

            if (operator == null) {
                operator = "";
                version = "";
            }

            boolean exactVersion =
                    (operator.equals("==") || operator.equals("==="))
                    && !version.isBlank()
                    && !version.contains(",");

            dependencies.add(
                    new ParsedDependency(
                            packageName,
                            version,
                            operator,
                            exactVersion
                    )
            );
        }

        return dependencies;
    }
}
