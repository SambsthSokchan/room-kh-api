package com.roomkh.service;

import com.roomkh.dto.request.UpdateProfileRequestDTO;
import com.roomkh.dto.response.UserResponseDTO;
import com.roomkh.exception.ConflictException;
import com.roomkh.exception.ResourceNotFoundException;
import com.roomkh.mapper.UserMapper;
import com.roomkh.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserProfileService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Transactional
    public UserResponseDTO updateProfile(Long userId, UpdateProfileRequestDTO request) {
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        String phone = request.getPhoneNumber() == null ? null : request.getPhoneNumber().trim();
        if (phone != null && phone.isEmpty()) {
            phone = null;
        }
        if (phone != null && userRepository.existsByPhoneNumberAndUserIdNot(phone, userId)) {
            throw new ConflictException("Phone number already in use");
        }
        user.setFullName(request.getFullName().trim());
        user.setPhoneNumber(phone);
        user.setLanguage(request.getLanguage());
        return userMapper.toResponse(userRepository.save(user));
    }
}