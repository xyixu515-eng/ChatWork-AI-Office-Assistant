package com.aiwork.helper.repository;

import com.aiwork.helper.entity.Group;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GroupRepository extends MongoRepository<Group, String> {

    Optional<Group> findByGroupId(String groupId);

    List<Group> findByGroupIdIn(List<String> groupIds);

    void deleteByGroupId(String groupId);

    boolean existsByGroupId(String groupId);
}
