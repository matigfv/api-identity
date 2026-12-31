package com.api.identity.shared.security;

import com.api.identity.application.oidc.OidcSettingsService;
import com.api.identity.shared.config.properties.JwtConverterProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
@Slf4j
@RequiredArgsConstructor
public class JwtAuthenticationConverter implements Converter<@NonNull Jwt, @NonNull AbstractAuthenticationToken> {
    private final JwtGrantedAuthoritiesConverter jwtGrantedAuthoritiesConverter =
            new JwtGrantedAuthoritiesConverter();

    private final JwtConverterProperties properties;
    private final OidcSettingsService oidcSettings;

    private static final String ROLE_PREFIX = "ROLE_";

    @Override
    public AbstractAuthenticationToken convert(@NonNull Jwt jwt) {

        Collection<GrantedAuthority> authorities = Stream
                .concat(jwtGrantedAuthoritiesConverter.convert(jwt).stream(), extractResourceRoles(jwt).stream())
                .collect(Collectors.toSet());

        String principalName = getPrincipleClaimName(jwt);
        if (principalName == null) {
            log.warn("El claim principal ('{}') no se encontró en el token JWT. Intentando usar 'sub' como fallback.",
                    properties.principleAttribute());
            principalName = jwt.getClaimAsString(JwtClaimNames.SUB);
            if (principalName == null) {
                log.error("""
                        Ni el claim principal configurado ('{}') ni 'sub' se encontraron en el token JWT.
                        Esto puede causar problemas de autenticación.
                        Usando el ID del JWT como último recurso.""", properties.principleAttribute());
                principalName = jwt.getId();
            }
        }

        return new JwtAuthenticationToken(
                jwt,
                authorities,
                principalName
        );
    }


    private Collection<? extends GrantedAuthority> extractResourceRoles(Jwt jwt) {
        var rolesClaim = oidcSettings.effective().rolesClaim();
        if (!(claimAt(jwt, rolesClaim) instanceof Collection<?> roles)) {
            log.debug("El claim '{}' no es una lista. No se extraerán roles.", rolesClaim);
            return Collections.emptyList();
        }

        return roles.stream()
                .map(String::valueOf)
                .filter(role -> role.startsWith(ROLE_PREFIX))
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toSet());
    }

    private Object claimAt(Jwt jwt, String path) {
        if (path.contains("://")) {
            return jwt.getClaim(path);
        }
        Object current = jwt.getClaims();
        for (String key : path.split("\\.")) {
            current = current instanceof Map<?, ?> map ? map.get(key) : null;
        }
        return current;
    }


    private String getPrincipleClaimName(Jwt jwt) {
        return Optional.ofNullable(properties.principleAttribute())
                .map(jwt::getClaimAsString)
                .orElseGet(() -> {
                    log.debug("El principle-attribute configurado '{}' no está presente o es nulo. Usando 'sub' como fallback.",
                            properties.principleAttribute());
                    return jwt.getClaimAsString(JwtClaimNames.SUB);
                });
    }
}