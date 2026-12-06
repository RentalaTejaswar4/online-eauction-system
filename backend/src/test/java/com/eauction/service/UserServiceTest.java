package com.eauction.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.eauction.dto.AdminUpdateUserRequest;
import com.eauction.dto.MessageResponse;
import com.eauction.dto.UserResponse;
import com.eauction.entity.Role;
import com.eauction.entity.RoleName;
import com.eauction.entity.User;
import com.eauction.repository.AuctionRepository;
import com.eauction.repository.BidRepository;
import com.eauction.repository.RoleRepository;
import com.eauction.repository.UserRepository;
import com.eauction.repository.WatchlistRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private AuctionRepository auctionRepository;

    @Mock
    private BidRepository bidRepository;

    @Mock
    private WatchlistRepository watchlistRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailVerificationService emailVerificationService;

    @Mock
    private PasswordResetService passwordResetService;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, roleRepository, auctionRepository, bidRepository,
                watchlistRepository, passwordEncoder, emailVerificationService, passwordResetService);
    }

    @Test
    void adminCannotDeactivateTheirOwnAccount() {
        User administrator = userWithId(1L, RoleName.ADMIN);
        when(userRepository.findById(1L)).thenReturn(Optional.of(administrator));

        assertThrows(IllegalStateException.class,
                () -> userService.setStatus(1L, false, administrator));
    }

    @Test
    void adminCannotDeactivateTheLastActiveAdministrator() {
        User administrator = userWithId(2L, RoleName.ADMIN);
        User actingAdministrator = userWithId(1L, RoleName.ADMIN);
        when(userRepository.findById(2L)).thenReturn(Optional.of(administrator));
        when(userRepository.countActiveVerifiedByRoleName(RoleName.ADMIN)).thenReturn(1L);

        assertThrows(IllegalStateException.class,
                () -> userService.setStatus(2L, false, actingAdministrator));
    }

    @Test
    void adminCannotRemoveTheLastActiveAdministratorRole() {
        User administrator = userWithId(1L, RoleName.ADMIN);
        User target = userWithId(2L, RoleName.ADMIN);
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(userRepository.findByEmailIgnoreCase("user2@example.com")).thenReturn(Optional.of(target));
        when(userRepository.countByRoleName(RoleName.ADMIN)).thenReturn(2L);
        when(userRepository.countActiveVerifiedByRoleName(RoleName.ADMIN)).thenReturn(1L);

        assertThrows(IllegalStateException.class, () -> userService.adminUpdate(2L,
                new AdminUpdateUserRequest("user2@example.com", "First", "Last", Set.of(RoleName.BUYER)),
                administrator));
    }

    @Test
    void changingEmailRequiresReverification() {
        User administrator = userWithId(1L, RoleName.ADMIN);
        User target = userWithId(2L, RoleName.BUYER);
        Role buyerRole = new Role(RoleName.BUYER);
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(userRepository.findByEmailIgnoreCase("new@example.com")).thenReturn(Optional.empty());
        when(roleRepository.findByName(RoleName.BUYER)).thenReturn(Optional.of(buyerRole));

        UserResponse updated = userService.adminUpdate(2L,
                new AdminUpdateUserRequest("new@example.com", "Updated", "Buyer", Set.of(RoleName.BUYER)),
                administrator);

        assertEquals("new@example.com", updated.email());
        assertFalse(updated.emailVerified());
        verify(emailVerificationService).sendVerificationEmail(target);
    }

    @Test
    void cannotDeleteAnAccountWithBidHistory() {
        User administrator = userWithId(1L, RoleName.ADMIN);
        User target = userWithId(2L, RoleName.BUYER);
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(auctionRepository.existsBySellerOrWinnerId(2L)).thenReturn(false);
        when(bidRepository.existsByBidderId(2L)).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> userService.delete(2L, administrator));
        verify(userRepository, never()).delete(target);
    }

    @Test
    void adminCanSendAResetLinkToTheRegisteredEmail() {
        User target = userWithId(2L, RoleName.BUYER);
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));

        MessageResponse response = userService.sendPasswordResetLink(2L);

        assertEquals("A password-reset link has been sent to the user's registered email.", response.message());
        verify(passwordResetService).requestReset(target.getEmail());
    }

    private User userWithId(Long id, RoleName roleName) {
        User user = new User("user" + id, "user" + id + "@example.com", "password", "First", "Last");
        user.setRoles(Set.of(new Role(roleName)));
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
