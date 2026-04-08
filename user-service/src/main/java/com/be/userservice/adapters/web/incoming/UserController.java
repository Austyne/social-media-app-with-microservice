package com.be.userservice.adapters.web.incoming;

import com.be.userservice.adapters.messaging.AddFriendCommand;
import com.be.userservice.adapters.messaging.ApiUser;
import com.be.userservice.adapters.messaging.CreateUserCommand;
import com.be.userservice.adapters.messaging.RemoveFriendCommand;
import com.be.userservice.adapters.web.UserApiDelegate;
import com.be.userservice.domain.User;
import com.be.userservice.domain.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.stream.Collectors;

@Service
public class UserController implements UserApiDelegate {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @Override
    public ResponseEntity<ApiUser> createUser(CreateUserCommand createUserCommand) {
        User user = userService.createUser(
                createUserCommand.getName(),
                createUserCommand.getEmail());

        ApiUser apiUser = new ApiUser();
        apiUser.setId(user.getId());
        apiUser.setEmail(user.getEmail());
        apiUser.setName(user.getName());
        apiUser.setFriends(user.getFriends().stream()
                .map(User::getId)
                .collect(Collectors.toList()));
        return ResponseEntity.status(HttpStatus.CREATED).body(apiUser);
    }

    @Override
    public ResponseEntity<ApiUser> getUserById(Integer id) {
        User user = userService.getUserById(id);

        ApiUser apiUser = new ApiUser();
        apiUser.setId(user.getId());
        apiUser.setEmail(user.getEmail());
        apiUser.setName(user.getName());
        apiUser.setFriends(user.getFriends().stream()
                .map(User::getId)
                .collect(Collectors.toList()));
        return ResponseEntity.ok(apiUser);
    }

    @Override
    public ResponseEntity<Void> addUserUserIdFriends(Integer userId, AddFriendCommand addFriendCommand) {
        userService.addFriend(userId, addFriendCommand.getFriendId());
        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<Void> deleteUserUserIdFriends(Integer userId, RemoveFriendCommand removeFriendCommand) {
        userService.removeFriend(userId, removeFriendCommand.getFriendId());
        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<Void> validateUserById(Integer userId) {
        boolean exists = userService.validateUser(userId);
        if (exists) {
            return ResponseEntity.ok().build();
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
