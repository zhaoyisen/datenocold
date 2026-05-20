package com.datenocold.server.api;

import com.datenocold.server.data.UserDataService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users/{userId}")
public class UserController {
    private final UserDataService userDataService;

    public UserController(UserDataService userDataService) {
        this.userDataService = userDataService;
    }

    @GetMapping("/profile")
    public Dtos.UserProfileDto getProfile(@PathVariable String userId) {
        return userDataService.getOrCreateUser(userId);
    }

    @PutMapping("/profile")
    public Dtos.UserProfileDto updateProfile(
            @PathVariable String userId,
            @Valid @RequestBody Dtos.UpsertUserProfileRequest request
    ) {
        return userDataService.updateUser(userId, request);
    }

    @GetMapping("/people")
    public List<Dtos.PersonProfileDto> people(
            @PathVariable String userId,
            @RequestParam(required = false) String keyword
    ) {
        return userDataService.people(userId, keyword);
    }

    @PostMapping("/people")
    public Dtos.PersonProfileDto createPerson(
            @PathVariable String userId,
            @Valid @RequestBody Dtos.UpsertPersonProfileRequest request
    ) {
        return userDataService.savePerson(userId, null, request);
    }

    @PutMapping("/people/{personId}")
    public Dtos.PersonProfileDto updatePerson(
            @PathVariable String userId,
            @PathVariable String personId,
            @Valid @RequestBody Dtos.UpsertPersonProfileRequest request
    ) {
        return userDataService.savePerson(userId, personId, request);
    }

    @DeleteMapping("/people/{personId}")
    public ResponseEntity<Void> deletePerson(@PathVariable String userId, @PathVariable String personId) {
        userDataService.deletePerson(userId, personId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/date-records")
    public List<Dtos.DateRecordDto> dateRecords(
            @PathVariable String userId,
            @RequestParam(required = false) String keyword
    ) {
        return userDataService.dateRecords(userId, keyword);
    }

    @PostMapping("/date-records")
    public Dtos.DateRecordDto createDateRecord(
            @PathVariable String userId,
            @Valid @RequestBody Dtos.CreateDateRecordRequest request
    ) {
        return userDataService.addDateRecord(userId, request);
    }

    @DeleteMapping("/date-records/{recordId}")
    public ResponseEntity<Void> deleteDateRecord(@PathVariable String userId, @PathVariable String recordId) {
        userDataService.deleteDateRecord(userId, recordId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/favorites")
    public List<Dtos.FavoriteDto> favorites(
            @PathVariable String userId,
            @RequestParam(required = false) String keyword
    ) {
        return userDataService.favorites(userId, keyword);
    }

    @PostMapping("/favorites")
    public Dtos.FavoriteDto createFavorite(
            @PathVariable String userId,
            @Valid @RequestBody Dtos.CreateFavoriteRequest request
    ) {
        return userDataService.addFavorite(userId, request);
    }

    @DeleteMapping("/favorites/{favoriteId}")
    public ResponseEntity<Void> deleteFavorite(@PathVariable String userId, @PathVariable String favoriteId) {
        userDataService.deleteFavorite(userId, favoriteId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/generations")
    public List<Dtos.GenerationDto> generations(
            @PathVariable String userId,
            @RequestParam(required = false) String keyword
    ) {
        return userDataService.generations(userId, keyword);
    }

    @DeleteMapping("/generations/{generationId}")
    public ResponseEntity<Void> deleteGeneration(@PathVariable String userId, @PathVariable String generationId) {
        userDataService.deleteGeneration(userId, generationId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteUserData(@PathVariable String userId) {
        userDataService.deleteUserData(userId);
        return ResponseEntity.noContent().build();
    }
}
