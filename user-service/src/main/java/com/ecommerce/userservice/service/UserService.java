package com.ecommerce.userservice.service;

import com.ecommerce.userservice.dto.*;
import com.ecommerce.userservice.event.UserEventPublisher;
import com.ecommerce.userservice.exception.ConflictException;
import com.ecommerce.userservice.exception.NotFoundException;
import com.ecommerce.userservice.exception.UnauthorizedException;
import com.ecommerce.userservice.mapper.AddressMapper;
import com.ecommerce.userservice.mapper.UserMapper;
import com.ecommerce.userservice.model.Address;
import com.ecommerce.userservice.model.RefreshToken;
import com.ecommerce.userservice.model.Role;
import com.ecommerce.userservice.model.User;
import com.ecommerce.userservice.model.UserRole;
import com.ecommerce.userservice.model.enums.RoleName;
import com.ecommerce.userservice.repository.*;
import com.ecommerce.userservice.security.CustomUserDetailsService;
import com.ecommerce.userservice.security.JwtTokenProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private UserPreferencesRepository userPreferencesRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtTokenProvider tokenProvider;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private AddressMapper addressMapper;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private CustomUserDetailsService customUserDetailsService;

    @Autowired(required = false)
    private UserEventPublisher userEventPublisher;

    @Value("${jwt.expiration-ms}")
    private long jwtExpirationInMs;

    @Transactional
    public UserRegistrationResponse registerUser(UserRegistrationRequest request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new ConflictException("Email address already in use.");
        }

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setPhoneNumber(request.getPhoneNumber());

        User savedUser = userRepository.save(user);

        // Assign default role
        Role customerRole = roleRepository.findByRoleName(RoleName.CUSTOMER)
                .orElseThrow(() -> new IllegalStateException("Role CUSTOMER is not configured."));
        UserRole userRole = new UserRole();
        userRole.setUser(savedUser);
        userRole.setRole(customerRole);
        userRoleRepository.save(userRole);

        if (userEventPublisher != null) {
            try {
                userEventPublisher.publishUserRegistered(savedUser);
            } catch (Exception ex) {
                log.warn("UserService::registerUser publishUserRegistered failed userId={} reason={}",
                        savedUser.getUserId(), ex.getMessage());
            }
        }

        UserRegistrationResponse response = new UserRegistrationResponse();
        response.setUserId(savedUser.getUserId());
        response.setEmail(savedUser.getEmail());
        response.setMessage("Registration successful. Please verify your email.");

        return response;
    }

    @Transactional
    public LoginResponse loginUser(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        String jwt = tokenProvider.generateToken(authentication);
        
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + request.getEmail()));

        user.setLastLoginAt(OffsetDateTime.now());
        userRepository.save(user);

        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user.getUserId());

        LoginResponse response = new LoginResponse();
        response.setAccessToken(jwt);
        response.setRefreshToken(refreshToken.getTokenHash());
        response.setExpiresIn(jwtExpirationInMs / 1000);
        response.setUser(userMapper.toUserProfile(user));
        
        return response;
    }

    @Transactional
    public TokenResponse refreshToken(RefreshTokenRequest request) {
        return refreshTokenService.findByToken(request.getRefreshToken())
                .map(refreshTokenService::verifyExpiration)
                .map(RefreshToken::getUser)
                .map(user -> {
                    UserDetails userDetails = customUserDetailsService.loadUserByUsername(user.getEmail());
                    String newAccessToken = tokenProvider.generateTokenFromUserDetails(userDetails);
                    TokenResponse response = new TokenResponse();
                    response.setAccessToken(newAccessToken);
                    response.setExpiresIn(jwtExpirationInMs / 1000);
                    return response;
                })
                .orElseThrow(() -> new UnauthorizedException("Invalid or expired refresh token."));
    }

    @Transactional
    public void logoutCurrentUser() {
        User user = getCurrentUser();
        refreshTokenService.deleteByUserId(user.getUserId());
    }

    public UserProfile getUserProfile() {
        User user = getCurrentUser();
        return userMapper.toUserProfile(user);
    }

    @Transactional
    public UserProfile updateUserProfile(UpdateUserProfileRequest request) {
        User user = getCurrentUser();
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setPhoneNumber(request.getPhoneNumber());
        User updatedUser = userRepository.save(user);
        return userMapper.toUserProfile(updatedUser);
    }

    public List<AddressResponse> getUserAddresses() {
        User user = getCurrentUser();
        return addressRepository.findByUserUserId(user.getUserId()).stream()
                .map(addressMapper::toAddressResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public AddressResponse addAddress(AddressRequest request) {
        User user = getCurrentUser();
        Address address = new Address();
        address.setUser(user);
        address.setAddressType(request.getAddressType());
        address.setDefault(request.isDefault());
        address.setFullName(request.getFullName());
        address.setPhoneNumber(request.getPhoneNumber());
        address.setAddressLine1(request.getAddressLine1());
        address.setAddressLine2(request.getAddressLine2());
        address.setCity(request.getCity());
        address.setState(request.getState());
        address.setPostalCode(request.getPostalCode());
        address.setCountry(request.getCountry());
        address.setLandmark(request.getLandmark());
        Address savedAddress = addressRepository.save(address);
        return addressMapper.toAddressResponse(savedAddress);
    }

    public AddressResponse getAddressById(String addressId) {
        User user = getCurrentUser();
        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new NotFoundException("Address not found"));
        if (!address.getUser().getUserId().equals(user.getUserId())) {
            throw new UnauthorizedException("You are not authorized to view this address");
        }
        return addressMapper.toAddressResponse(address);
    }

    @Transactional
    public AddressResponse updateAddress(String addressId, AddressRequest request) {
        User user = getCurrentUser();
        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new NotFoundException("Address not found"));
        if (!address.getUser().getUserId().equals(user.getUserId())) {
            throw new UnauthorizedException("You are not authorized to update this address");
        }
        address.setAddressType(request.getAddressType());
        address.setDefault(request.isDefault());
        address.setFullName(request.getFullName());
        address.setPhoneNumber(request.getPhoneNumber());
        address.setAddressLine1(request.getAddressLine1());
        address.setAddressLine2(request.getAddressLine2());
        address.setCity(request.getCity());
        address.setState(request.getState());
        address.setPostalCode(request.getPostalCode());
        address.setCountry(request.getCountry());
        address.setLandmark(request.getLandmark());
        Address updatedAddress = addressRepository.save(address);
        return addressMapper.toAddressResponse(updatedAddress);
    }

    @Transactional
    public void deleteAddress(String addressId) {
        User user = getCurrentUser();
        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new NotFoundException("Address not found"));
        if (!address.getUser().getUserId().equals(user.getUserId())) {
            throw new UnauthorizedException("You are not authorized to delete this address");
        }
        addressRepository.delete(address);
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) {
            throw new UnauthorizedException("Unauthorized");
        }
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Unauthorized"));
    }

}
