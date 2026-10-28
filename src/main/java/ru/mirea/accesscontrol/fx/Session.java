package ru.mirea.accesscontrol.fx;

import ru.mirea.accesscontrol.model.AppUser;

public record Session(AppUser user, String roleName, boolean admin) {

    public int userId() {
        return user.getId();
    }
}
