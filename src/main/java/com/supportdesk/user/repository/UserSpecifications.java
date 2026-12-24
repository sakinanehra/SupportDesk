package com.supportdesk.user.repository;

import com.supportdesk.common.util.InputNormalizer;
import com.supportdesk.user.entity.Role;
import com.supportdesk.user.entity.User;
import com.supportdesk.user.entity.UserStatus;
import org.springframework.data.jpa.domain.Specification;

/** Building blocks for the user list query. forCompany(...) is ALWAYS the first block. */
public final class UserSpecifications {

    private UserSpecifications() {
    }

    public static Specification<User> forCompany(Long companyId) {
        return (root, query, cb) -> cb.equal(root.get("company").get("id"), companyId);
    }

    public static Specification<User> hasRole(Role role) {
        return (root, query, cb) -> cb.equal(root.get("role"), role);
    }

    public static Specification<User> hasStatus(UserStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<User> matches(String text) {
        String pattern = InputNormalizer.likePattern(text);
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("name")), pattern, InputNormalizer.LIKE_ESCAPE),
                cb.like(cb.lower(root.get("email")), pattern, InputNormalizer.LIKE_ESCAPE));
    }
}
