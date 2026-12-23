package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class RepairRequestService {

    private final RepairRequestRepository repository;
    private final CustomerProfileRepository profileRepository;

    public RepairRequestService(RepairRequestRepository repository,
                                CustomerProfileRepository profileRepository) {
        this.repository = repository;
        this.profileRepository = profileRepository;
    }

    public RepairRequestResponse create(RepairRequestCreateRequest request) {
        RepairRequest listing = new RepairRequest();
        listing.setOwner(getOwner(request.customerId()));
        listing.setTitle(request.title().trim());
        listing.setDescription(request.description().trim());
        listing.setCategoryTags(normalizeTags(request.categoryTags()));
        return toResponse(repository.save(listing));
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RepairRequestResponse findById(Long id) {
        return toResponse(getListing(id));
    }

    public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
        RepairRequest listing = getListing(id);
        listing.setOwner(getOwner(request.customerId()));
        listing.setTitle(request.title().trim());
        listing.setDescription(request.description().trim());
        listing.setCategoryTags(normalizeTags(request.categoryTags()));
        return toResponse(repository.save(listing));
    }

    public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
        RepairRequest listing = getListing(id);
        if (request.customerId() != null) {
            listing.setOwner(getOwner(request.customerId()));
        }
        if (request.title() != null) {
            listing.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            listing.setDescription(request.description().trim());
        }
        if (request.categoryTags() != null) {
            listing.setCategoryTags(normalizeTags(request.categoryTags()));
        }
        return toResponse(repository.save(listing));
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> searchByTag(String tag) {
        if (tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return repository.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> findByOwnerId(Long ownerId) {
        getOwner(ownerId);
        return repository.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private RepairRequest getListing(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Repair request not found: " + id));
    }

    private CustomerProfile getOwner(Long ownerId) {
        return profileRepository.findById(ownerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer profile not found: " + ownerId));
    }

    private Set<String> normalizeTags(Set<String> tags) {
        return tags.stream().map(String::trim).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private RepairRequestResponse toResponse(RepairRequest listing) {
        return new RepairRequestResponse(
                listing.getId(),
                listing.getTitle(),
                listing.getDescription(),
                listing.getCategoryTags().stream().sorted().toList(),
                listing.getOwner().getId());
    }
}
