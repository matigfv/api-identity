package com.api.identity.unit.architecture

import spock.lang.Shared
import spock.lang.Specification

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.regex.Pattern
import java.util.stream.Collectors

class PackageDependencyRulesTest extends Specification {

    static final String ROOT = "com.api.identity"
    static final Pattern IMPORT = Pattern.compile("^import\\s+(?:static\\s+)?(" + Pattern.quote(ROOT) + "\\.[\\w.]+);", Pattern.MULTILINE)

    @Shared
    List<Path> sources = Files.walk(Paths.get("src/main/java"))
            .filter { it.toString().endsWith(".java") }
            .collect(Collectors.toList())

    private static String layerOf(String fqn) {
        def parts = fqn.substring(ROOT.length() + 1).split("\\.") as List<String>
        parts.size() > 2 ? parts[0] : null
    }

    private List<String> violations(String fromLayer, Set<String> forbiddenLayers) {
        sources.findAll { layerOf(packageOf(it)) == fromLayer }.collectMany { file ->
            def matcher = IMPORT.matcher(Files.readString(file))
            def found = []
            while (matcher.find()) {
                def target = matcher.group(1)
                if (layerOf(target) in forbiddenLayers) {
                    found << "${file.fileName} -> ${target}".toString()
                }
            }
            found
        }
    }

    private static String packageOf(Path file) {
        def matcher = Pattern.compile("^package\\s+([\\w.]+);", Pattern.MULTILINE).matcher(Files.readString(file))
        matcher.find() ? matcher.group(1) + ".X" : ROOT + ".x"
    }

    def "sources - should be discovered so the rules are not vacuous"() {
        expect:
        sources.size() > 140
    }

    def "domain - should not depend on dto, api, application or infrastructure"() {
        expect:
        violations("domain", ["dto", "api", "application", "infrastructure"] as Set) == []
    }

    def "dto - should not depend on api, application or infrastructure"() {
        expect:
        violations("dto", ["api", "application", "infrastructure"] as Set) == []
    }

    def "application - should not depend on api"() {
        expect:
        violations("application", ["api"] as Set) == []
    }

    def "infrastructure - should not depend on api"() {
        expect:
        violations("infrastructure", ["api"] as Set) == []
    }
}
