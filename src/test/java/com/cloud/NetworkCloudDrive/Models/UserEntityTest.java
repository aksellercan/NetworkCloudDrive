package com.cloud.NetworkCloudDrive.Models;

import com.cloud.NetworkCloudDrive.Models.Enum.UserRole;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class UserEntityTest {

    @Test
    void newUser_hasExpectedDefaults() {
        UserEntity user = new UserEntity();

        assertEquals(UserRole.GUEST, user.getRole());
        assertEquals(0L, user.getPasswordUpdateCount());
        assertNull(user.getPasswordUpdatedAt());
        assertFalse(user.isUsesKeys());
        assertNull(user.getLastLogin());
        assertNull(user.getRegisteredAt());
    }

    @Test
    void constructor_setsIdentityFields() {
        UserEntity user = new UserEntity("alice", "alice@example.com", "hash", UserRole.ADMIN);

        assertEquals("alice", user.getName());
        assertEquals("alice@example.com", user.getMail());
        assertEquals("hash", user.getPassword());
        assertEquals(UserRole.ADMIN, user.getRole());
    }

    @Test
    void incrementPasswordUpdateCount_incrementsByOne() {
        UserEntity user = new UserEntity();

        user.incrementPasswordUpdateCount();
        user.incrementPasswordUpdateCount();

        assertEquals(2L, user.getPasswordUpdateCount());
    }

    @Test
    void setPasswordUpdateCount_overridesValue() {
        UserEntity user = new UserEntity();

        user.setPasswordUpdateCount(7L);

        assertEquals(7L, user.getPasswordUpdateCount());
    }

    @Test
    void updatePasswordUpdatedAt_setsCurrentTimestamp() {
        UserEntity user = new UserEntity();
        Instant before = Instant.now();

        user.updatePasswordUpdatedAt();

        assertNotNull(user.getPasswordUpdatedAt());
        assertFalse(user.getPasswordUpdatedAt().isBefore(before));
        assertFalse(user.getPasswordUpdatedAt().isAfter(Instant.now()));
    }

    @Test
    void onPasswordChange_incrementsCountAndSetsTimestamp() {
        UserEntity user = new UserEntity();

        user.onPasswordChange();

        assertEquals(1L, user.getPasswordUpdateCount());
        assertNotNull(user.getPasswordUpdatedAt());
    }

    @Test
    void onPasswordChange_calledTwice_incrementsCountTwice() {
        UserEntity user = new UserEntity();

        user.onPasswordChange();
        user.onPasswordChange();

        assertEquals(2L, user.getPasswordUpdateCount());
    }

    @Test
    void usesKeys_canBeToggled() {
        UserEntity user = new UserEntity();

        user.setUsesKeys(true);
        assertTrue(user.isUsesKeys());

        user.setUsesKeys(false);
        assertFalse(user.isUsesKeys());
    }
}
