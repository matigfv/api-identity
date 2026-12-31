package com.api.identity.infrastructure.system;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Slf4j
@Component
public class DockerHubReleases {
    private static final Pattern VERSION = Pattern.compile("\\d+\\.\\d+\\.\\d+");
    private static final Duration CACHE_TIME = Duration.ofHours(6);
    private static final Duration TIMEOUT = Duration.ofSeconds(3);

    private final boolean enabled;
    private final RestClient restClient;
    private final Map<String, CachedVersion> cache = new ConcurrentHashMap<>();

    public DockerHubReleases(@Value("${app.update-check.enabled:true}") boolean enabled) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(TIMEOUT);
        factory.setReadTimeout(TIMEOUT);
        this.enabled = enabled;
        this.restClient = RestClient.builder().baseUrl("https://hub.docker.com").requestFactory(factory).build();
    }

    public Optional<String> latestVersion(String service) {
        if (!enabled) {
            return Optional.empty();
        }
        var cached = cache.get(service);
        if (cached == null || cached.fetchedAt().isBefore(Instant.now().minus(CACHE_TIME))) {
            cached = new CachedVersion(fetch(service), Instant.now());
            cache.put(service, cached);
        }
        return Optional.ofNullable(cached.version());
    }

    public static boolean isNewer(String candidate, String current) {
        return candidate != null && current != null && VERSION.matcher(current).matches()
                && compare(candidate, current) > 0;
    }

    private String fetch(String service) {
        try {
            var body = restClient.get()
                    .uri("/v2/repositories/mferrerovilas/{service}/tags?page_size=25", service)
                    .retrieve()
                    .body(JsonNode.class);
            if (body == null) {
                return null;
            }
            return body.path("results").valueStream()
                    .map(tag -> tag.path("name").asString(""))
                    .filter(name -> VERSION.matcher(name).matches())
                    .max(DockerHubReleases::compare)
                    .orElse(null);
        } catch (RestClientException e) {
            log.debug("Could not check the latest version of {}: {}", service, e.getMessage());
            return null;
        }
    }

    private static int compare(String left, String right) {
        return Arrays.compare(parts(left), parts(right));
    }

    private static int[] parts(String version) {
        return Arrays.stream(version.split("\\.")).mapToInt(Integer::parseInt).toArray();
    }

    private record CachedVersion(String version, Instant fetchedAt) {
    }
}
