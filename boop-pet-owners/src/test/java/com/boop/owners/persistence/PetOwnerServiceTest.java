package com.boop.owners.persistence;

import com.boop.exception.BoopNotFoundException;
import com.boop.owners.dto.PetOwnerDataFullResponse;
import com.boop.owners.dto.PetOwnerRequest;
import com.boop.owners.mapper.PetOwnerMapper;
import com.boop.owners.persistence.entity.PetOwner;
import com.boop.owners.persistence.repository.PetOwnerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PetOwnerServiceTest {

    @Mock
    private PetOwnerMapper mapper;
    @Mock
    private PetOwnerRepository repository;

    private PetOwnerService service() {
        return new PetOwnerService(mapper, repository);
    }

    private PetOwner owner() {
        return PetOwner.builder()
                .login("owner1")
                .phone("+100")
                .email("owner@example.com")
                .firstName("Alex")
                .lastName("Owner")
                .about("about")
                .build();
    }

    private PetOwnerRequest request() {
        return new PetOwnerRequest("owner1", "+100", "owner@example.com", "secret", "Alex", "Owner", "about");
    }

    private PetOwnerDataFullResponse response() {
        return new PetOwnerDataFullResponse(
                1L, "owner1", "+100", "owner@example.com", "Alex", "Owner", "about",
                List.of(), List.of());
    }

    @Test
    void getById_returnsMappedOwner() {
        PetOwner owner = owner();
        when(repository.findById(1L)).thenReturn(Optional.of(owner));
        when(mapper.toResponse(owner)).thenReturn(response());

        assertThat(service().getById(1L)).isEqualTo(response());
    }

    @Test
    void getById_throwsWhenMissing() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().getById(9L))
                .isInstanceOf(BoopNotFoundException.class)
                .hasMessageContaining("9");
    }

    @Test
    void findByLogin_returnsMappedOwner() {
        PetOwner owner = owner();
        when(repository.findPetOwnerByLogin("owner1")).thenReturn(Optional.of(owner));
        when(mapper.toResponse(owner)).thenReturn(response());

        assertThat(service().findByLogin("owner1")).isEqualTo(response());
    }

    @Test
    void create_mapsRequestToEntityAndSaves() {
        when(repository.save(any())).thenReturn(owner());
        when(mapper.toResponse(any())).thenReturn(response());

        service().create(request());

        ArgumentCaptor<PetOwner> captor = ArgumentCaptor.forClass(PetOwner.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getLogin()).isEqualTo("owner1");
        assertThat(captor.getValue().getEmail()).isEqualTo("owner@example.com");
    }

    @Test
    void update_changesOnlyMutableContactFields() {
        PetOwner owner = owner();
        when(repository.findById(1L)).thenReturn(Optional.of(owner));
        when(repository.save(owner)).thenReturn(owner);
        when(mapper.toResponse(owner)).thenReturn(response());
        PetOwnerRequest changed = new PetOwnerRequest(
                "ignored", "ignored", "new@example.com", "secret", "Ignored", "Ignored", "ignored");

        service().update(1L, changed);

        assertThat(owner.getEmail()).isEqualTo("new@example.com");
        assertThat(owner.getPhone()).isEqualTo("ignored");
        assertThat(owner.getLogin()).isEqualTo("owner1");
    }

    @Test
    void update_throwsWhenMissing() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().update(9L, request()))
                .isInstanceOf(BoopNotFoundException.class);
    }

    @Test
    void delete_removesOwner() {
        assertThat(service().delete(1L)).isTrue();

        verify(repository).deleteById(1L);
    }

    @Test
    void getAll_mapsRepositoryResult() {
        List<PetOwner> owners = List.of(owner());
        when(repository.findAll()).thenReturn(owners);
        when(mapper.toResponses(owners)).thenReturn(List.of(response()));

        assertThat(service().getAllPetOwners()).hasSize(1);
    }
}
