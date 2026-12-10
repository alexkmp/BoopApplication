package com.boop.keycloak;

import com.boop.admin.dto.CreateUserRequest;
import com.boop.admin.dto.KeycloakUserInfo;
import com.boop.admin.dto.KeycloakUserRole;
import com.boop.admin.dto.UpdateUserRequest;
import com.boop.grpc.KeycloakAdminGrpc.KeycloakAdminBlockingStub;
import com.boop.grpc.MessageTypes.*;
import com.google.protobuf.Empty;
import io.micrometer.core.instrument.binder.grpc.ObservationGrpcClientInterceptor;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class KeycloakApiService {

    private static final long DEADLINE_SECONDS = 5;

    private Logger log = LoggerFactory.getLogger(KeycloakApiService.class);

    @GrpcClient(value = "keycloakAdmin", interceptors = {ObservationGrpcClientInterceptor.class})
    private KeycloakAdminBlockingStub keycloakAdminBlockingStub;

    /**
     * Deadline должен задаваться на каждый вызов: gRPC-дедлайн абсолютный,
     * обёрнутый при старте приложения stub через несколько минут уже истёк бы.
     */
    private KeycloakAdminBlockingStub stubWithDeadline() {
        return keycloakAdminBlockingStub.withDeadlineAfter(DEADLINE_SECONDS, TimeUnit.SECONDS);
    }

    private KeycloakUserInfo mapToUserDto(GetUserReply userReply) {
        return new KeycloakUserInfo(
                userReply.getUuid(),
                userReply.getLogin(),
                userReply.getFirstname(),
                userReply.getLastName(),
                userReply.getEmail(),
                userReply.getEmailVerified(),
                userReply.getRoleArrayList().stream().map(this::mapToUserRole).collect(Collectors.toUnmodifiableList())
        );
    }

    private KeycloakUserRole mapToUserRole(GetRoleReply roleReply) {
        return new KeycloakUserRole(
                roleReply.getName(),
                roleReply.getDescription()
        );
    }

    public List<KeycloakUserInfo> getAll() {
        log.debug("Get all users registered in keycloak");
        AllUsersReply allUsersInfo = stubWithDeadline().getAllUsersInfo(Empty.newBuilder().build());
        return allUsersInfo.getUserArrayList().stream().map(this::mapToUserDto).collect(Collectors.toUnmodifiableList());
    }

    public KeycloakUserInfo getUserInfoById(String userId) {
        log.debug("Get user by userId: {}", userId);
        GetUserByIdRequest request = GetUserByIdRequest.newBuilder().setUuid(userId).build();
        GetUserReply userInfoById = stubWithDeadline().getUserInfoById(request);
        return mapToUserDto(userInfoById);
    }

    public KeycloakUserInfo getUserInfoByUsername(String username, Boolean exact) {
        log.debug("Get user by username: {}, exact: {}", username, exact);
        GetUserByUsernameRequest request = GetUserByUsernameRequest.newBuilder().setUsername(username).setExact(exact).build();
        GetUserReply userInfoById = stubWithDeadline().getUserInfoByUsername(request);
        return mapToUserDto(userInfoById);
    }

    public String createUser(CreateUserRequest createUserRequest) {
        log.debug("Create user in keycloak, request: {}", createUserRequest);
        com.boop.grpc.MessageTypes.CreateUserRequest request = com.boop.grpc.MessageTypes.CreateUserRequest.newBuilder()
                .setLogin(createUserRequest.login())
                .setFirstName(createUserRequest.firstName())
                .setLastName(createUserRequest.lastName())
                .setPassword(createUserRequest.password())
                .setEmail(createUserRequest.email()).build();
        CreateUserReply user = stubWithDeadline().createUser(request);
        return user.getUuid();
    }

    public Boolean updateUser(String userId, UpdateUserRequest updateUserRequest) {
        log.debug("Update user in keycloak, userId: {}, request: {}", userId, updateUserRequest);
        com.boop.grpc.MessageTypes.UpdateUserRequest request = com.boop.grpc.MessageTypes.UpdateUserRequest.newBuilder()
                .setUuid(userId)
                .setFirstName(updateUserRequest.firstName())
                .setLastName(updateUserRequest.lastName())
                .setPassword(updateUserRequest.password())
                .setEmail(updateUserRequest.email())
                .build();
        stubWithDeadline().updateUser(request);
        return true;
    }

    public Boolean deleteUser(String userId) {
        log.debug("Delete user with userId: {}", userId);
        DeleteUserRequest request = DeleteUserRequest.newBuilder()
                .setUuid(userId).build();
        stubWithDeadline().deleteUser(request);
        return true;
    }

    public Boolean assignRole(String userId, String roleName) {
        log.debug("Assign role to user with userId: {}, role: {}", userId, roleName);
        AssignRoleToUserRequest request = AssignRoleToUserRequest.newBuilder()
                .setUuid(userId)
                .setRoleName(roleName).build();
        stubWithDeadline().assignRole(request);
        return true;
    }

    public Boolean removeRole(String userId, String roleName) {
        log.debug("Remove role from user with userId: {}, role: {}", userId, roleName);
        RemoveRoleToUserRequest request = RemoveRoleToUserRequest.newBuilder()
                .setUuid(userId)
                .setRoleName(roleName).build();
        stubWithDeadline().removeRole(request);
        return true;
    }

    public Boolean createRole(KeycloakUserRole keycloakUserRoleRequest) {
        log.debug("Create role in realm, request: ", keycloakUserRoleRequest);
        CreateRoleRequest request = CreateRoleRequest.newBuilder()
                .setName(keycloakUserRoleRequest.name())
                .setDescription(keycloakUserRoleRequest.description())
                .build();
        stubWithDeadline().createRole(request);
        return true;
    }

    public List<KeycloakUserRole> getAllRoles() {
        log.debug("Get all roles in realm");
        AllRolesReply allRoles = stubWithDeadline().getAllRoles(Empty.newBuilder().build());
        return allRoles.getRoleArrayList().stream().map(this::mapToUserRole).collect(Collectors.toUnmodifiableList());
    }

    public KeycloakUserRole getRoleByName(String roleName) {
        log.debug("Get role by name: {}", roleName);
        GetRoleByNameRequest request = GetRoleByNameRequest.newBuilder()
                .setName(roleName).build();
        GetRoleReply role = stubWithDeadline().getRoleByName(request);
        return mapToUserRole(role);
    }
}
