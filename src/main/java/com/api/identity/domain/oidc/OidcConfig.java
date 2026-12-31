package com.api.identity.domain.oidc;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "oidc_config")
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class OidcConfig {

    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id;

    @Column(name = "issuer_url", nullable = false)
    private String issuerUrl;

    @Column(name = "jwks_url")
    private String jwksUrl;

    @Column(name = "roles_claim")
    private String rolesClaim;

    private String scope;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "oidc_clients", joinColumns = @JoinColumn(name = "config_id"))
    @MapKeyColumn(name = "app")
    @Column(name = "client_id")
    private Map<String, String> clients = new HashMap<>();
}
