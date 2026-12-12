package com.boop.specialists.persistence;

import com.boop.exception.BoopNotFoundException;
import com.boop.specialists.dto.PetSpecialistDataFullResponse;
import com.boop.specialists.dto.PetSpecialistRequest;
import com.boop.specialists.mapper.PetSpecialistMapper;
import com.boop.specialists.persistence.entity.PetSpecialist;
import com.boop.specialists.persistence.repository.PetSpecialistRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PetSpecialistServiceTest {

    @Mock
    private PetSpecialistRepository repository;
    @Mock
    private PetSpecialistMapper mapper;

    private PetSpecialistService service() {
        return new PetSpecialistService(repository, mapper);
    }

    private PetSpecialist specialist() {
        return new PetSpecialist("spec1", "+200", "spec@example.com", "Sam", "Spec", "about");
    }

    private PetSpecialistRequest request() {
        return new PetSpecialistRequest("spec1", "+200", "spec@example.com", "secret", "Sam", "Spec", "about");
    }

    private PetSpecialistDataFullResponse response() {
        return new PetSpecialistDataFullResponse(
                1L, "spec1", "+200", "spec@example.com", "Sam", "Spec", "about",
                List.of(), List.of(), List.of());
    }

    @Test
    void getById_returnsMappedSpecialist() {
        PetSpecialist specialist = specialist();
        when(repository.findById(1L)).thenReturn(Optional.of(specialist));
        when(mapper.toResponse(specialist)).thenReturn(response());

        assertThat(service().getById(1L)).isEqualTo(response());
    }

    @Test
    void getById_throwsWhenMissing() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().getById(9L))
                .isInstanceOf(BoopNotFoundException.class);
    }

    @Test
    void findByLogin_returnsMappedSpecialist() {
        PetSpecialist specialist = specialist();
        when(repository.findPetSpecialistByLogin("spec1")).thenReturn(Optional.of(specialist));
        when(mapper.toResponse(specialist)).thenReturn(response());

        assertThat(service().findByLogin("spec1")).isEqualTo(response());
    }

    @Test
    void create_savesSpecialistFromRequest() {
        when(repository.save(any())).thenReturn(specialist());
        when(mapper.toResponse(any())).thenReturn(response());

        service().create(request());

        ArgumentCaptor<PetSpecialist> captor = ArgumentCaptor.forClass(PetSpecialist.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getLogin()).isEqualTo("spec1");
        assertThat(captor.getValue().getEmail()).isEqualTo("spec@example.com");
    }

    @Test
    void update_changesMutableContactFields() {
        PetSpecialist specialist = specialist();
        when(repository.findById(1L)).thenReturn(Optional.of(specialist));
        when(repository.save(specialist)).thenReturn(specialist);
        when(mapper.toResponse(specialist)).thenReturn(response());
        PetSpecialistRequest changed = new PetSpecialistRequest(
                "ignored", "+999", "new@example.com", "secret", "Ignored", "Ignored", "ignored");

        service().update(1L, changed);

        assertThat(specialist.getPhone()).isEqualTo("+999");
        assertThat(specialist.getEmail()).isEqualTo("new@example.com");
        assertThat(specialist.getLogin()).isEqualTo("spec1");
    }

    @Test
    void delete_removesSpecialist() {
        assertThat(service().delete(1L)).isTrue();

        verify(repository).deleteById(1L);
    }

    @Test
    void getAll_mapsRepositoryResult() {
        List<PetSpecialist> specialists = List.of(specialist());
        when(repository.findAll()).thenReturn(specialists);
        when(mapper.toResponses(specialists)).thenReturn(List.of(response()));

        assertThat(service().getAllPetSpecialists()).hasSize(1);
    }

    @Test
    void update_usesSameCacheRegionAsGetById() throws Exception {
        CachePut put = PetSpecialistService.class
                .getMethod("update", Long.class, PetSpecialistRequest.class)
                .getAnnotation(CachePut.class);
        Cacheable cacheable = PetSpecialistService.class
                .getMethod("getById", Long.class)
                .getAnnotation(Cacheable.class);
        CacheEvict evict = PetSpecialistService.class
                .getMethod("delete", Long.class)
                .getAnnotation(CacheEvict.class);

        assertThat(put.value()).containsExactly("specialist.byId");
        assertThat(put.value()).isEqualTo(cacheable.value());
        assertThat(evict.value()).isEqualTo(cacheable.value());
    }
}
