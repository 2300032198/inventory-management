package com.stockflow.supplier.service;

import com.stockflow.supplier.dto.PagedResponse;
import com.stockflow.supplier.dto.SupplierAddressRequest;
import com.stockflow.supplier.dto.SupplierAddressResponse;
import com.stockflow.supplier.dto.SupplierContactRequest;
import com.stockflow.supplier.dto.SupplierContactResponse;
import com.stockflow.supplier.dto.SupplierProductRequest;
import com.stockflow.supplier.dto.SupplierProductResponse;
import com.stockflow.supplier.dto.SupplierRequest;
import com.stockflow.supplier.dto.SupplierResponse;
import com.stockflow.supplier.entity.Supplier;
import com.stockflow.supplier.entity.SupplierAddress;
import com.stockflow.supplier.entity.SupplierContact;
import com.stockflow.supplier.entity.SupplierProduct;
import com.stockflow.supplier.entity.SupplierStatus;
import com.stockflow.supplier.event.SupplierEventEnvelope;
import com.stockflow.supplier.event.SupplierEventOutboxService;
import com.stockflow.supplier.exception.SupplierException;
import com.stockflow.supplier.repository.SupplierAddressRepository;
import com.stockflow.supplier.repository.SupplierContactRepository;
import com.stockflow.supplier.repository.SupplierProductRepository;
import com.stockflow.supplier.repository.SupplierRepository;
import com.stockflow.supplier.repository.SupplierSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class SupplierService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "displayName", "legalName", "supplierCode", "status", "currency", "leadTimeDays", "createdAt", "updatedAt"
    );

    private final SupplierRepository supplierRepository;
    private final SupplierAddressRepository addressRepository;
    private final SupplierContactRepository contactRepository;
    private final SupplierProductRepository productRepository;
    private final SupplierEventOutboxService outboxService;
    private final ProductReferenceClient productReferenceClient;

    public SupplierService(
            SupplierRepository supplierRepository,
            SupplierAddressRepository addressRepository,
            SupplierContactRepository contactRepository,
            SupplierProductRepository productRepository,
            SupplierEventOutboxService outboxService,
            ProductReferenceClient productReferenceClient
    ) {
        this.supplierRepository = supplierRepository;
        this.addressRepository = addressRepository;
        this.contactRepository = contactRepository;
        this.productRepository = productRepository;
        this.outboxService = outboxService;
        this.productReferenceClient = productReferenceClient;
    }

    @Transactional
    public SupplierResponse create(SupplierRequest request, String actorId) {
        String code = request.supplierCode().trim().toUpperCase();
        String regId = normalizeOptional(request.registrationIdentifier());

        if (supplierRepository.existsBySupplierCodeIgnoreCase(code)) {
            throw new SupplierException(HttpStatus.CONFLICT, "SUPPLIER_CODE_EXISTS",
                    "A supplier with code '" + code + "' already exists.");
        }
        if (regId != null && supplierRepository.existsByRegistrationIdentifier(regId)) {
            throw new SupplierException(HttpStatus.CONFLICT, "SUPPLIER_REG_ID_EXISTS",
                    "A supplier with registration identifier '" + regId + "' already exists.");
        }

        Supplier supplier = new Supplier(
                code,
                request.legalName(),
                request.displayName(),
                request.description(),
                request.email(),
                request.phone(),
                request.website(),
                request.taxIdentifier(),
                regId,
                request.paymentTerms(),
                request.currency(),
                request.leadTimeDays(),
                request.status() == null ? SupplierStatus.UNDER_REVIEW : request.status(),
                request.notes(),
                actorId
        );
        Supplier saved = supplierRepository.save(supplier);
        outboxService.enqueueSupplierEvent(SupplierEventEnvelope.SUPPLIER_CREATED, saved, actorId);
        return toDetailResponse(saved);
    }

    @Transactional(readOnly = true)
    public SupplierResponse getById(String id) {
        return toDetailResponse(findSupplierOrThrow(id));
    }

    @Transactional(readOnly = true)
    public SupplierResponse getByCode(String code) {
        Supplier supplier = supplierRepository.findBySupplierCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new SupplierException(HttpStatus.NOT_FOUND, "SUPPLIER_NOT_FOUND",
                        "Supplier not found for code: " + code));
        return toDetailResponse(supplier);
    }

    @Transactional(readOnly = true)
    public PagedResponse<SupplierResponse> list(
            String search,
            SupplierStatus status,
            String countryCode,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        String safeSort = (sortBy != null && ALLOWED_SORT_FIELDS.contains(sortBy)) ? sortBy : "createdAt";
        Sort.Direction dir = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(dir, safeSort));

        Page<Supplier> result = supplierRepository.findAll(
                SupplierSpecifications.withFilters(search, status, countryCode),
                pageable
        );
        return new PagedResponse<>(
                result.getContent().stream().map(this::toSummaryResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.isFirst(), result.isLast()
        );
    }

    @Transactional
    public SupplierResponse update(String id, SupplierRequest request, String actorId) {
        Supplier supplier = findSupplierOrThrow(id);
        String code = request.supplierCode().trim().toUpperCase();
        String regId = normalizeOptional(request.registrationIdentifier());

        if (supplierRepository.existsBySupplierCodeIgnoreCaseAndIdNot(code, id)) {
            throw new SupplierException(HttpStatus.CONFLICT, "SUPPLIER_CODE_EXISTS",
                    "A supplier with code '" + code + "' already exists.");
        }
        if (regId != null && supplierRepository.existsByRegistrationIdentifierAndIdNot(regId, id)) {
            throw new SupplierException(HttpStatus.CONFLICT, "SUPPLIER_REG_ID_EXISTS",
                    "A supplier with registration identifier '" + regId + "' already exists.");
        }

        supplier.updateDetails(
                code, request.legalName(), request.displayName(), request.description(),
                request.email(), request.phone(), request.website(), request.taxIdentifier(),
                regId, request.paymentTerms(), request.currency(), request.leadTimeDays(),
                request.notes(), actorId
        );
        Supplier saved = supplierRepository.save(supplier);
        outboxService.enqueueSupplierEvent(SupplierEventEnvelope.SUPPLIER_UPDATED, saved, actorId);
        return toDetailResponse(saved);
    }

    @Transactional
    public SupplierResponse changeStatus(String id, SupplierStatus targetStatus, String actorId) {
        Supplier supplier = findSupplierOrThrow(id);
        if (!supplier.getStatus().canTransitionTo(targetStatus)) {
            throw new SupplierException(HttpStatus.BAD_REQUEST, "SUPPLIER_INVALID_STATUS_TRANSITION",
                    "Cannot transition supplier from " + supplier.getStatus() + " to " + targetStatus + ".");
        }
        supplier.changeStatus(targetStatus, actorId);
        Supplier saved = supplierRepository.save(supplier);

        String eventType = switch (targetStatus) {
            case ACTIVE -> SupplierEventEnvelope.SUPPLIER_ACTIVATED;
            case SUSPENDED -> SupplierEventEnvelope.SUPPLIER_SUSPENDED;
            case INACTIVE -> SupplierEventEnvelope.SUPPLIER_DEACTIVATED;
            default -> SupplierEventEnvelope.SUPPLIER_UPDATED;
        };
        outboxService.enqueueSupplierEvent(eventType, saved, actorId);
        return toDetailResponse(saved);
    }

    @Transactional
    public SupplierResponse deactivate(String id, String actorId) {
        return changeStatus(id, SupplierStatus.INACTIVE, actorId);
    }

    // ---- Addresses ----

    @Transactional
    public SupplierAddressResponse addAddress(String supplierId, SupplierAddressRequest request) {
        Supplier supplier = findSupplierOrThrow(supplierId);
        if (request.primary()) {
            addressRepository.clearPrimaryForType(supplierId, request.addressType());
        }
        SupplierAddress address = new SupplierAddress(
                supplier, request.addressType(), request.addressLine1(), request.addressLine2(),
                request.city(), request.state(), request.postalCode(), request.countryCode(), request.primary()
        );
        return toAddressResponse(addressRepository.save(address));
    }

    @Transactional
    public SupplierAddressResponse updateAddress(String supplierId, String addressId, SupplierAddressRequest request) {
        SupplierAddress address = addressRepository.findByIdAndSupplierId(addressId, supplierId)
                .orElseThrow(() -> new SupplierException(HttpStatus.NOT_FOUND, "SUPPLIER_ADDRESS_NOT_FOUND",
                        "Supplier address not found."));
        if (request.primary()) {
            addressRepository.clearPrimaryForType(supplierId, request.addressType());
        }
        address.update(
                request.addressType(), request.addressLine1(), request.addressLine2(),
                request.city(), request.state(), request.postalCode(), request.countryCode(), request.primary()
        );
        return toAddressResponse(addressRepository.save(address));
    }

    @Transactional
    public void deleteAddress(String supplierId, String addressId) {
        SupplierAddress address = addressRepository.findByIdAndSupplierId(addressId, supplierId)
                .orElseThrow(() -> new SupplierException(HttpStatus.NOT_FOUND, "SUPPLIER_ADDRESS_NOT_FOUND",
                        "Supplier address not found."));
        addressRepository.delete(address);
    }

    // ---- Contacts ----

    @Transactional
    public SupplierContactResponse addContact(String supplierId, SupplierContactRequest request) {
        Supplier supplier = findSupplierOrThrow(supplierId);
        if (request.primaryContact()) {
            contactRepository.clearPrimaryForSupplier(supplierId);
        }
        SupplierContact contact = new SupplierContact(
                supplier, request.name(), request.designation(), request.email(), request.phone(), request.primaryContact()
        );
        return toContactResponse(contactRepository.save(contact));
    }

    @Transactional
    public SupplierContactResponse updateContact(String supplierId, String contactId, SupplierContactRequest request) {
        SupplierContact contact = contactRepository.findByIdAndSupplierId(contactId, supplierId)
                .orElseThrow(() -> new SupplierException(HttpStatus.NOT_FOUND, "SUPPLIER_CONTACT_NOT_FOUND",
                        "Supplier contact not found."));
        if (request.primaryContact()) {
            contactRepository.clearPrimaryForSupplier(supplierId);
        }
        contact.update(request.name(), request.designation(), request.email(), request.phone(),
                request.primaryContact(), request.active());
        return toContactResponse(contactRepository.save(contact));
    }

    @Transactional
    public SupplierContactResponse deactivateContact(String supplierId, String contactId) {
        SupplierContact contact = contactRepository.findByIdAndSupplierId(contactId, supplierId)
                .orElseThrow(() -> new SupplierException(HttpStatus.NOT_FOUND, "SUPPLIER_CONTACT_NOT_FOUND",
                        "Supplier contact not found."));
        contact.deactivate();
        return toContactResponse(contactRepository.save(contact));
    }

    // ---- Supplier-Product relationships ----

    @Transactional
    public SupplierProductResponse linkProduct(
            String supplierId,
            SupplierProductRequest request,
            String actorId,
            String authorizationHeader
    ) {
        Supplier supplier = findSupplierOrThrow(supplierId);
        String productId = request.productId().trim();
        if (productRepository.existsBySupplierIdAndProductId(supplierId, productId)) {
            throw new SupplierException(HttpStatus.CONFLICT, "SUPPLIER_PRODUCT_EXISTS",
                    "Product is already linked to this supplier.");
        }
        productReferenceClient.validateProductExists(productId, authorizationHeader);

        if (request.preferredSupplier()) {
            productRepository.clearPreferredForProduct(productId);
        }
        SupplierProduct sp = new SupplierProduct(
                supplier, productId, request.supplierSku(), request.supplierProductName(),
                request.unitPrice(), request.currency(), request.minimumOrderQuantity(),
                request.leadTimeDays(), request.preferredSupplier()
        );
        SupplierProduct saved = productRepository.save(sp);
        outboxService.enqueueSupplierProductEvent(SupplierEventEnvelope.SUPPLIER_PRODUCT_LINKED, saved, actorId);
        return toProductResponse(saved);
    }

    @Transactional
    public SupplierProductResponse updateLinkedProduct(
            String supplierId,
            String mappingId,
            SupplierProductRequest request,
            String actorId
    ) {
        SupplierProduct sp = productRepository.findByIdAndSupplierId(mappingId, supplierId)
                .orElseThrow(() -> new SupplierException(HttpStatus.NOT_FOUND, "SUPPLIER_PRODUCT_NOT_FOUND",
                        "Supplier-product mapping not found."));
        if (request.preferredSupplier()) {
            productRepository.clearPreferredForProduct(sp.getProductId());
        }
        sp.update(request.supplierSku(), request.supplierProductName(), request.unitPrice(),
                request.currency(), request.minimumOrderQuantity(), request.leadTimeDays(),
                request.preferredSupplier(), request.active());
        SupplierProduct saved = productRepository.save(sp);
        outboxService.enqueueSupplierProductEvent(SupplierEventEnvelope.SUPPLIER_PRODUCT_UPDATED, saved, actorId);
        return toProductResponse(saved);
    }

    private Supplier findSupplierOrThrow(String id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new SupplierException(HttpStatus.NOT_FOUND, "SUPPLIER_NOT_FOUND",
                        "Supplier not found: " + id));
    }

    private String normalizeOptional(String v) {
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    private SupplierResponse toSummaryResponse(Supplier s) {
        List<SupplierAddressResponse> addresses = addressRepository
                .findBySupplierIdOrderByAddressTypeAscCreatedAtAsc(s.getId())
                .stream().map(this::toAddressResponse).toList();
        List<SupplierContactResponse> contacts = contactRepository
                .findBySupplierIdOrderByPrimaryContactDescNameAsc(s.getId())
                .stream().map(this::toContactResponse).toList();
        return new SupplierResponse(
                s.getId(), s.getSupplierCode(), s.getLegalName(), s.getDisplayName(), s.getDescription(),
                s.getEmail(), s.getPhone(), s.getWebsite(), s.getTaxIdentifier(), s.getRegistrationIdentifier(),
                s.getPaymentTerms(), s.getCurrency(), s.getLeadTimeDays(), s.getStatus(),
                s.getStatus().isEligibleForProcurement(), s.getNotes(), s.getVersion(),
                s.getCreatedAt(), s.getUpdatedAt(), s.getCreatedBy(), s.getUpdatedBy(),
                addresses, contacts, List.of()
        );
    }

    private SupplierResponse toDetailResponse(Supplier s) {
        List<SupplierAddressResponse> addresses = addressRepository
                .findBySupplierIdOrderByAddressTypeAscCreatedAtAsc(s.getId())
                .stream().map(this::toAddressResponse).toList();
        List<SupplierContactResponse> contacts = contactRepository
                .findBySupplierIdOrderByPrimaryContactDescNameAsc(s.getId())
                .stream().map(this::toContactResponse).toList();
        List<SupplierProductResponse> products = productRepository
                .findBySupplierIdOrderByCreatedAtDesc(s.getId())
                .stream().map(this::toProductResponse).toList();
        return new SupplierResponse(
                s.getId(), s.getSupplierCode(), s.getLegalName(), s.getDisplayName(), s.getDescription(),
                s.getEmail(), s.getPhone(), s.getWebsite(), s.getTaxIdentifier(), s.getRegistrationIdentifier(),
                s.getPaymentTerms(), s.getCurrency(), s.getLeadTimeDays(), s.getStatus(),
                s.getStatus().isEligibleForProcurement(), s.getNotes(), s.getVersion(),
                s.getCreatedAt(), s.getUpdatedAt(), s.getCreatedBy(), s.getUpdatedBy(),
                addresses, contacts, products
        );
    }

    private SupplierAddressResponse toAddressResponse(SupplierAddress a) {
        return new SupplierAddressResponse(
                a.getId(), a.getAddressType(), a.getAddressLine1(), a.getAddressLine2(),
                a.getCity(), a.getState(), a.getPostalCode(), a.getCountryCode(),
                a.isPrimary(), a.getCreatedAt(), a.getUpdatedAt()
        );
    }

    private SupplierContactResponse toContactResponse(SupplierContact c) {
        return new SupplierContactResponse(
                c.getId(), c.getName(), c.getDesignation(), c.getEmail(), c.getPhone(),
                c.isPrimaryContact(), c.isActive(), c.getCreatedAt(), c.getUpdatedAt()
        );
    }

    private SupplierProductResponse toProductResponse(SupplierProduct sp) {
        return new SupplierProductResponse(
                sp.getId(), sp.getSupplier().getId(), sp.getProductId(), sp.getSupplierSku(),
                sp.getSupplierProductName(), sp.getUnitPrice(), sp.getCurrency(),
                sp.getMinimumOrderQuantity(), sp.getLeadTimeDays(), sp.isPreferredSupplier(),
                sp.isActive(), sp.getCreatedAt(), sp.getUpdatedAt()
        );
    }
}
