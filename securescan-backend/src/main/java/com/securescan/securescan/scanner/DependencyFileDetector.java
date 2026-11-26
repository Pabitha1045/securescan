
package com.securescan.securescan.scanner;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class DependencyFileDetector {

    public List<DependencyFile> detectFiles(List<String> filePaths) {

        List<DependencyFile> dependencies = new ArrayList<>();

        for (String path : filePaths) {

            String fileName = path.substring(
                    path.lastIndexOf("/") + 1
            );

            String ecosystem = identifyEcosystem(fileName);

            if (ecosystem != null) {
                dependencies.add(
                        new DependencyFile(
                                fileName,
                                path,
                                ecosystem
                        )
                );
            }
        }

        return dependencies;
    }

    private String identifyEcosystem(String fileName) {

        if (fileName.equals("requirements.txt")
             || fileName.equals("req.txt")
                || fileName.equals("pyproject.toml")) {
            return "PYTHON";
        }

        if (fileName.equals("package-lock.json")
                || fileName.equals("package.json")) {
            return "NPM";
        }

        if (fileName.equals("pom.xml")) {
            return "MAVEN";
        }

        return null;
    }
}
