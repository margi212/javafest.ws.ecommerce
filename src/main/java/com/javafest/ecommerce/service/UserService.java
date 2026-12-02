package com.javafest.ecommerce.service;

import com.javafest.ecommerce.domain.Address;
import com.javafest.ecommerce.domain.AppUser;
import com.javafest.ecommerce.dto.AddressRequest;
import com.javafest.ecommerce.dto.AddressResponse;
import com.javafest.ecommerce.dto.UserRegistrationRequest;
import com.javafest.ecommerce.dto.UserResponse;
import com.javafest.ecommerce.repository.AddressRepository;
import com.javafest.ecommerce.repository.AppUserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
public class UserService {

    private final AppUserRepository userRepository;
    private final AddressRepository addressRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(AppUserRepository userRepository,
                       AddressRepository addressRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse register(UserRegistrationRequest req) {
        if (userRepository.existsByEmail(req.email())) {
            throw new IllegalArgumentException("Email already in use: " + req.email());
        }
        AppUser user = new AppUser();
        user.setEmail(req.email());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setFirstName(req.firstName());
        user.setLastName(req.lastName());
        user.setPhone(req.phone());
        user.setRole("CUSTOMER");
        user.setProvider("LOCAL");
        AppUser saved = userRepository.save(user);
        log.info("Registered new user email={}", saved.getEmail());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return userRepository.findById(id)
            .map(this::toResponse)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
    }

    @Transactional(readOnly = true)
    public UserResponse findByEmail(String email) {
        return userRepository.findByEmail(email)
            .map(this::toResponse)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + email));
    }

    @Transactional
    public UserResponse updateProfile(Long id, UserRegistrationRequest req) {
        AppUser user = userRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        user.setFirstName(req.firstName());
        user.setLastName(req.lastName());
        user.setPhone(req.phone());
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public AddressResponse addAddress(Long userId, AddressRequest req) {
        AppUser user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        if (Boolean.TRUE.equals(req.isDefault())) {
            addressRepository.findByUserIdAndIsDefaultTrue(userId)
                .ifPresent(a -> { a.setIsDefault(false); addressRepository.save(a); });
        }
        Address address = new Address();
        address.setUser(user);
        address.setLabel(req.label() != null ? req.label() : "HOME");
        address.setLine1(req.line1());
        address.setLine2(req.line2());
        address.setCity(req.city());
        address.setState(req.state());
        address.setPostalCode(req.postalCode());
        address.setCountry(req.country() != null ? req.country() : "IN");
        address.setIsDefault(Boolean.TRUE.equals(req.isDefault()));
        return toAddressResponse(addressRepository.save(address));
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> getAddresses(Long userId) {
        return addressRepository.findByUserId(userId).stream()
            .map(this::toAddressResponse)
            .toList();
    }

    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        Address address = addressRepository.findById(addressId)
            .orElseThrow(() -> new IllegalArgumentException("Address not found: " + addressId));
        if (!address.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Address does not belong to user");
        }
        addressRepository.delete(address);
    }

    @Transactional
    public void blockUser(Long userId) {
        AppUser user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        user.setActive(false);
        userRepository.save(user);
        log.info("Blocked user id={}", userId);
    }

    @Transactional
    public void unblockUser(Long userId) {
        AppUser user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        user.setActive(true);
        userRepository.save(user);
        log.info("Unblocked user id={}", userId);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAllUsers() {
        return userRepository.findAll().stream()
            .map(this::toResponse)
            .toList();
    }

    private UserResponse toResponse(AppUser u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getFirstName(), u.getLastName(),
            u.getPhone(), u.getRole(), u.getProvider(), u.getVerified(), u.getActive(), u.getCreatedAt());
    }

    private AddressResponse toAddressResponse(Address a) {
        return new AddressResponse(a.getId(), a.getLabel(), a.getLine1(), a.getLine2(),
            a.getCity(), a.getState(), a.getPostalCode(), a.getCountry(), a.getIsDefault());
    }
}
