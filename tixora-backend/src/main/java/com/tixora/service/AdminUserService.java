package com.tixora.service;

import com.tixora.dto.admin.AdminUserPageResponse;
import com.tixora.dto.admin.AdminUserResponse;
import com.tixora.entity.Role;
import com.tixora.entity.User;
import com.tixora.repository.BookingRepository;
import com.tixora.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class AdminUserService {
    private static final int MAX_PAGE_SIZE = 100;

    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;

    public AdminUserService(UserRepository userRepository, BookingRepository bookingRepository) {
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
    }

    public AdminUserPageResponse searchCustomers(String search, int page, int size) {
        validatePaging(page, size);
        String normalizedSearch = (search == null || search.isBlank())
                ? null : search.trim().toLowerCase(Locale.ROOT);

        Page<User> result = userRepository.searchByRole(
                Role.CUSTOMER,
                normalizedSearch,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );

        return new AdminUserPageResponse(
                result.getContent().stream().map(user -> toResponse(user, null)).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.isFirst(), result.isLast()
        );
    }

    public AdminUserResponse getCustomer(Long userId) {
        User user = findCustomer(userId);
        return toResponse(user, bookingRepository.countByCustomer_Id(userId));
    }

    public void ensureCustomerExists(Long userId) {
        findCustomer(userId);
    }

    private User findCustomer(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));
        if (user.getRole() != Role.CUSTOMER) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found");
        }
        return user;
    }

    private AdminUserResponse toResponse(User user, Long totalBookings) {
        return new AdminUserResponse(user.getId(), user.getFullName(), user.getEmail(),
                user.isEnabled(), user.getCreatedAt(), user.getUpdatedAt(), totalBookings);
    }

    private void validatePaging(int page, int size) {
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Page must be zero or greater");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Page size must be between 1 and " + MAX_PAGE_SIZE);
        }
    }
}
