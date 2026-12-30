package com.api.identity.application.apikeys;

import com.api.identity.domain.apikeys.ApiKey;
import com.api.identity.shared.exception.EntityNotFoundException;
import com.api.identity.dto.apikeys.ApiKeyDTO;
import com.api.identity.dto.apikeys.ApiKeyIdentity;
import com.api.identity.dto.apikeys.CreateApiKeyRequest;
import com.api.identity.dto.apikeys.CreatedApiKey;
import com.api.identity.domain.apikeys.ApiKeyRepository;
import com.api.identity.application.users.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ApiKeyService {

    private static final String KEY_START = "key_";
    private static final int KEY_BYTES = 32;
    private static final int PREFIX_LENGTH = 12;

    private final ApiKeyRepository apiKeyRepository;
    private final ApiService apiService;
    private final UserService userService;
    private final SecureRandom random = new SecureRandom();

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public CreatedApiKey create(CreateApiKeyRequest request) {
        byte[] bytes = new byte[KEY_BYTES];
        random.nextBytes(bytes);
        String key = KEY_START + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        ApiKey saved = apiKeyRepository.save(ApiKey.builder()
                .api(apiService.getOrCreate(request.app()))
                .workspaceId(request.workspaceId())
                .createdBy(userService.getAuthenticatedUser().getId())
                .name(request.name().strip())
                .keyHash(hash(key))
                .keyPrefix(key.substring(0, PREFIX_LENGTH))
                .build());

        return new CreatedApiKey(toDTO(saved), key);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<ApiKeyDTO> list(Long workspaceId, String app) {
        return apiKeyRepository.findByWorkspaceIdAndApiNameAndRevokedAtIsNullOrderByCreatedAt(workspaceId, app)
                .stream()
                .map(ApiKeyService::toDTO)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void revoke(Long id) {
        ApiKey key = apiKeyRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("La API key no existe"));
        if (key.getRevokedAt() == null) {
            key.setRevokedAt(LocalDateTime.now());
        }
    }

    /** No user needed: holding the key is the credential, and it only reveals what that key is. */
    @Transactional(readOnly = true)
    public ApiKeyIdentity introspect(String key) {
        return apiKeyRepository.findByKeyHashAndRevokedAtIsNull(hash(key))
                .map(found -> new ApiKeyIdentity(found.getId(), found.getWorkspaceId(), found.getApi().getName(),
                        found.getName(), found.getCreatedBy()))
                .orElseThrow(() -> new EntityNotFoundException("La API key no es válida"));
    }

    private static String hash(String key) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(key.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    private static ApiKeyDTO toDTO(ApiKey key) {
        return new ApiKeyDTO(key.getId(), key.getWorkspaceId(), key.getApi().getName(), key.getName(),
                key.getKeyPrefix(), key.getCreatedAt());
    }
}
