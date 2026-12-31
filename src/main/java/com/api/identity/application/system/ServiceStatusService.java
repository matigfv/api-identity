package com.api.identity.application.system;

import com.api.identity.domain.apikeys.Api;
import com.api.identity.domain.apikeys.ApiRepository;
import com.api.identity.dto.admin.ServiceHeartbeat;
import com.api.identity.dto.admin.ServiceState;
import com.api.identity.dto.admin.ServiceStatusDTO;
import com.api.identity.infrastructure.system.DockerHubReleases;
import com.api.identity.infrastructure.system.OwnHealth;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Strings;
import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class ServiceStatusService {
    private static final String SELF = "identity";
    private static final String API_PREFIX = "api-";
    private static final Duration SILENCE_LIMIT = Duration.ofSeconds(45);

    private final ApiRepository apiRepository;
    private final DockerHubReleases releases;
    private final OwnHealth ownHealth;
    private final BuildProperties buildProperties;
    private final Map<String, Beat> beats = new ConcurrentHashMap<>();

    public void record(ServiceHeartbeat heartbeat, Instant at) {
        beats.put(heartbeat.name(), new Beat(heartbeat, at));
    }

    public List<ServiceStatusDTO> statuses(Instant now) {
        var self = status(SELF, ownHealth.isUp() ? ServiceState.UP : ServiceState.DEGRADED, buildProperties.getVersion(), now);
        var apps = apiRepository.findAll().stream()
                .map(Api::getName)
                .filter(name -> Strings.CS.startsWith(name, API_PREFIX))
                .sorted()
                .map(name -> appStatus(name, now));
        return Stream.concat(Stream.of(self), apps).toList();
    }

    private ServiceStatusDTO appStatus(String app, Instant now) {
        var beat = beats.get(app);
        if (beat == null) {
            return status(app, ServiceState.OFFLINE, null, null);
        }
        var state = beat.at().isBefore(now.minus(SILENCE_LIMIT)) ? ServiceState.OFFLINE
                : beat.heartbeat().healthy() ? ServiceState.UP : ServiceState.DEGRADED;
        return status(app, state, beat.heartbeat().version(), beat.at());
    }

    private ServiceStatusDTO status(String name, ServiceState state, String version, Instant lastSeen) {
        var latest = releases.latestVersion(Strings.CS.removeStart(name, API_PREFIX)).orElse(null);
        return ServiceStatusDTO.builder()
                .name(name)
                .state(state)
                .version(version)
                .latestVersion(latest)
                .updateAvailable(DockerHubReleases.isNewer(latest, version))
                .lastSeen(lastSeen)
                .build();
    }

    private record Beat(ServiceHeartbeat heartbeat, Instant at) {
    }
}
