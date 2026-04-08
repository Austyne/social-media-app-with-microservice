package com.be.userservice.domain;

import com.be.userservice.adapters.messaging.*;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Transactional
public class UserService {
    private final UserRepository userRepository;
    private final RabbitMqMessageSender messageSender;

    public UserService(UserRepository userRepository, RabbitMqMessageSender messageSender) {
        this.userRepository = userRepository;
        this.messageSender = messageSender;
    }

    private List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public User createUser(String name, String email) {
        if (userRepository.findAll().stream()
                .anyMatch(u -> u.getEmail().equals(email))) {
            throw new UserAlreadyExistsException("User with email " + email + " already exists");
        }

        User user = new User(email, name);
        User savedUser = userRepository.save(user);

        UserCreatedEvent event = new UserCreatedEvent();
        event.setUserId(savedUser.getId());
        event.setName(savedUser.getName());
        messageSender.sendUserCreatedEvent(event);

        return savedUser;
    }

    public User getUserById(Integer id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User with id " + id + " not found"));
    }

    public void addFriend(Integer userId, Integer friendId) {
        User user = getUserById(userId);
        User friend = getUserById(friendId);

        List<Integer> friendsIds = user.getFriends().stream().map(User::getId).toList();
        for(Integer friendId1 : friendsIds){
            if(friendId1.equals(friendId)){
                throw new IllegalArgumentException("User with id " + userId + " already has friend with id " + friendId);
            }
        }

        if(friend == null) {
            throw new UserNotFoundException("Friend with id " + friendId + " not found");
        }

        if (userId.equals(friendId)) {
            throw new IllegalArgumentException("Cannot add yourself as a friend");
        }

        Boolean userExists = validateUser(userId);

        if (userExists){
            user.addFriend(friend);
            userRepository.save(user);


            FriendAddedEvent event = new FriendAddedEvent();
            event.setUserId(userId);
            event.setFriendId(friendId);
            messageSender.sendFriendAddedEvent(event);
        }else{
            throw new UserNotFoundException("cannot add fiend as user with id " + userId + " not found");
        }
    }

    public void removeFriend(Integer userId, Integer friendId) {
        User user = getUserById(userId);
        user.removeFriend(friendId);
        userRepository.save(user);

        FriendRemovedEvent event = new FriendRemovedEvent();
        event.setUserId(userId);
        event.setFriendId(friendId);
        messageSender.sendFriendRemovedEvent(event);
    }

    public Boolean validateUser(Integer userId) {
        return userRepository.existsById(userId);
    }

}
