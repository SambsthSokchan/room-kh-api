package com.roomkh;

import com.roomkh.entity.User;
import com.roomkh.mapper.UserMapper;
import com.roomkh.repository.UserRepository;
import com.roomkh.service.impl.AdminServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminUsersServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final AdminServiceImpl service = new AdminServiceImpl(
            null, users, null, null, null, null, null, null, null, new UserMapper());

    @Test
    void mapsAllUsersToResponseDtos() {
        when(users.findAll()).thenReturn(List.of(
                User.builder().userId(1L).fullName("First").email("first@example.com").build(),
                User.builder().userId(2L).fullName("Second").email("second@example.com").build()));

        var result = service.getUsers();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getUserId()).isEqualTo(1L);
        assertThat(result.get(0).getEmail()).isEqualTo("first@example.com");
        assertThat(result.get(1).getFullName()).isEqualTo("Second");
    }

    @Test
    void returnsEmptyListWhenNoUsersExist() {
        when(users.findAll()).thenReturn(List.of());

        assertThat(service.getUsers()).isEmpty();
    }
}