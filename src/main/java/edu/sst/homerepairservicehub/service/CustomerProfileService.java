package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class CustomerProfileService {

    private final CustomerProfileRepository repository;

    public CustomerProfileService(CustomerProfileRepository repository) {
        this.repository = repository;
    }

    public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
        String email = normalizeEmail(request.email());
        requireEmailFree(email, null);

        CustomerProfile profile = new CustomerProfile();
        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setDescription(request.description().trim());
        profile.setAreaTags(normalizeTags(request.areaTags()));
        return save(profile);
    }

    @Transactional(readOnly = true)
    public List<CustomerProfileResponse> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CustomerProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
        CustomerProfile profile = getProfile(id);
        String email = normalizeEmail(request.email());
        requireEmailFree(email, id);

        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setDescription(request.description().trim());
        profile.setAreaTags(normalizeTags(request.areaTags()));
        return save(profile);
    }

    public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
        CustomerProfile profile = getProfile(id);

        if (request.email() != null) {
            String email = normalizeEmail(request.email());
            requireEmailFree(email, id);
            profile.setEmail(email);
        }
        if (request.name() != null) {
            profile.setName(request.name().trim());
        }
        if (request.description() != null) {
            profile.setDescription(request.description().trim());
        }
        if (request.areaTags() != null) {
            profile.setAreaTags(normalizeTags(request.areaTags()));
        }
        return save(profile);
    }

    @Transactional(readOnly = true)
    public List<CustomerProfileResponse> searchByTag(String tag) {
        if (tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return repository.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    private CustomerProfile getProfile(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer profile not found: " + id));
    }

    private void requireEmailFree(String email, Long currentId) {
        repository.findByEmailIgnoreCase(email)
                .filter(other -> !other.getId().equals(currentId))
                .ifPresent(other -> {
                    throw emailConflict();
                });
    }

    private CustomerProfileResponse save(CustomerProfile profile) {
        try {
            // Flush now so a concurrent duplicate email is reported as 409, not 500.
            return toResponse(repository.saveAndFlush(profile));
        } catch (DataIntegrityViolationException ex) {
            throw emailConflict();
        }
    }

    private ResponseStatusException emailConflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Contact email is already in use");
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private Set<String> normalizeTags(Set<String> tags) {
        return tags.stream().map(String::trim).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private CustomerProfileResponse toResponse(CustomerProfile profile) {
        return new CustomerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getDescription(),
                profile.getAreaTags().stream().sorted().toList());
    }
}
