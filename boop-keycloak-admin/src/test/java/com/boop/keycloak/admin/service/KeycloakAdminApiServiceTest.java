package com.boop.keycloak.admin.service;

import com.boop.exception.BoopKeycloakException;
import com.boop.grpc.MessageTypes.GetUserReply;
import com.boop.grpc.MessageTypes.UpdateUserRequest;
import com.boop.keycloak.admin.config.KeycloakAdminApiProperties;
import com.boop.keycloak.admin.config.KeycloakAdminCacheProperties;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.ClientResource;
import org.keycloak.admin.client.resource.ClientsResource;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.RoleMappingResource;
import org.keycloak.admin.client.resource.RoleResource;
import org.keycloak.admin.client.resource.RoleScopeResource;
import org.keycloak.admin.client.resource.RolesResource;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class KeycloakAdminApiServiceTest {

    private static final String REALM = "boop-app-realm";
    private static final String CLIENT_UUID = "client-uuid";
    private static final String USER_ID = "user-id";
    private static final String LOGIN = "alex";
    private static final String ROLE = "OWNER";

    @Mock private Keycloak keycloak;
    @Mock private RealmResource realm;
    @Mock private UsersResource users;
    @Mock private UserResource user;
    @Mock private RoleMappingResource roleMapping;
    @Mock private RoleScopeResource roleScope;
    @Mock private ClientsResource clients;
    @Mock private ClientResource client;
    @Mock private RolesResource roles;
    @Mock private RoleResource roleResource;

    private KeycloakAdminApiService service;
    private KeycloakAdminApiProperties apiProperties;
    private UserRepresentation userRepresentation;
    private RoleRepresentation roleRepresentation;

    @BeforeEach
    void setUp() {
        apiProperties = new KeycloakAdminApiProperties(REALM, CLIENT_UUID, "http://localhost:8080", "admin", "secret");
        service = new KeycloakAdminApiService(
                apiProperties,
                keycloak,
                new KeycloakAdminCacheProperties(true, Duration.ofSeconds(45), 1000));

        userRepresentation = new UserRepresentation();
        userRepresentation.setId(USER_ID);
        userRepresentation.setUsername(LOGIN);
        userRepresentation.setEmail("alex@example.com");
        userRepresentation.setFirstName("Alex");
        userRepresentation.setLastName("Kumpel");
        userRepresentation.setEmailVerified(true);

        roleRepresentation = new RoleRepresentation();
        roleRepresentation.setName(ROLE);
        roleRepresentation.setDescription("Owner role");

        lenient().when(keycloak.realm(REALM)).thenReturn(realm);
        lenient().when(realm.users()).thenReturn(users);
        lenient().when(users.get(USER_ID)).thenReturn(user);
        lenient().when(user.toRepresentation()).thenReturn(userRepresentation);
        lenient().when(user.roles()).thenReturn(roleMapping);
        lenient().when(roleMapping.clientLevel(CLIENT_UUID)).thenReturn(roleScope);
        lenient().when(roleScope.listAll()).thenReturn(List.of(roleRepresentation));
        lenient().when(realm.clients()).thenReturn(clients);
        lenient().when(clients.get(CLIENT_UUID)).thenReturn(client);
        lenient().when(client.roles()).thenReturn(roles);
        lenient().when(roles.get(ROLE)).thenReturn(roleResource);
        lenient().when(roleResource.toRepresentation()).thenReturn(roleRepresentation);
    }

    @Test
    void getUserInfoById_cachesSuccessfulLookup() {
        GetUserReply first = service.getUserInfoById(USER_ID);
        GetUserReply second = service.getUserInfoById(USER_ID);

        assertThat(second).isEqualTo(first);
        assertThat(second.getLogin()).isEqualTo(LOGIN);
        verify(users, times(1)).get(USER_ID);
        verify(roleScope, times(1)).listAll();
    }

    @Test
    void getUserInfoByUsername_cachesSuccessfulLookup() {
        when(users.searchByUsername(LOGIN, true)).thenReturn(List.of(userRepresentation));

        service.getUserInfoByUsername(LOGIN, true);
        service.getUserInfoByUsername(LOGIN, true);

        verify(users, times(1)).searchByUsername(LOGIN, true);
        verify(users, times(1)).get(USER_ID);
    }

    @Test
    void getUserInfoByUsername_keepsExactAndPartialKeysSeparate() {
        when(users.searchByUsername(LOGIN, true)).thenReturn(List.of(userRepresentation));
        when(users.searchByUsername(LOGIN, false)).thenReturn(List.of(userRepresentation));

        service.getUserInfoByUsername(LOGIN, true);
        service.getUserInfoByUsername(LOGIN, false);

        verify(users, times(1)).searchByUsername(LOGIN, true);
        verify(users, times(1)).searchByUsername(LOGIN, false);
    }

    @Test
    void updateUser_invalidatesCachedProfile() {
        service.getUserInfoById(USER_ID);
        clearInvocations(users);

        UpdateUserRequest request = UpdateUserRequest.newBuilder()
                .setUuid(USER_ID)
                .setFirstName("Updated")
                .build();
        service.updateUser(request);

        service.getUserInfoById(USER_ID);

        verify(users, times(3)).get(USER_ID); // two calls inside update + one reload
    }

    @Test
    void deleteUser_invalidatesCachedProfile() {
        when(users.delete(USER_ID)).thenReturn(Response.noContent().build());
        service.getUserInfoById(USER_ID);
        clearInvocations(users);

        service.deleteUser(USER_ID);
        service.getUserInfoById(USER_ID);

        verify(users, times(1)).get(USER_ID);
    }

    @Test
    void assignRole_invalidatesCachedProfile() {
        service.getUserInfoById(USER_ID);
        clearInvocations(users);

        service.assignRole(USER_ID, ROLE);
        service.getUserInfoById(USER_ID);

        verify(users, times(2)).get(USER_ID); // assign + reload
    }

    @Test
    void missingUser_isNotCached() {
        when(users.searchByUsername("missing", true)).thenReturn(List.of());

        assertThatThrownBy(() -> service.getUserInfoByUsername("missing", true))
                .isInstanceOf(BoopKeycloakException.class);
        assertThatThrownBy(() -> service.getUserInfoByUsername("missing", true))
                .isInstanceOf(BoopKeycloakException.class);

        verify(users, times(2)).searchByUsername("missing", true);
    }

    @Test
    void cacheDisabled_alwaysLoadsFromKeycloak() {
        service = new KeycloakAdminApiService(
                apiProperties,
                keycloak,
                new KeycloakAdminCacheProperties(false, Duration.ofSeconds(45), 1000));

        service.getUserInfoById(USER_ID);
        service.getUserInfoById(USER_ID);

        verify(users, times(2)).get(USER_ID);
        verify(user, times(2)).toRepresentation();
    }

    @Test
    void getUserInfoById_doesNotCacheFailures() {
        when(users.get("missing-id")).thenThrow(new BoopKeycloakException("not found"));

        assertThatThrownBy(() -> service.getUserInfoById("missing-id"))
                .isInstanceOf(BoopKeycloakException.class);
        assertThatThrownBy(() -> service.getUserInfoById("missing-id"))
                .isInstanceOf(BoopKeycloakException.class);

        verify(users, times(2)).get("missing-id");
        verify(roleScope, never()).listAll();
        verify(users, never()).searchByUsername(any(), any());
    }
}
