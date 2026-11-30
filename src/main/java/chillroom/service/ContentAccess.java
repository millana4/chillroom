package chillroom.service;

import chillroom.entity.User;
import chillroom.exception.ForbiddenException;

public final class ContentAccess {
    private ContentAccess() {}

    public static void checkOwner(User owner, String username) {
        if (!owner.getUsername().equals(username)) {
            throw new ForbiddenException("This is not your content");
        }
    }
}
