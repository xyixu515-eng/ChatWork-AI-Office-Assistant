package com.aiwork.helper.service.impl;

import com.aiwork.helper.dto.response.GroupResponse;
import com.aiwork.helper.entity.Group;
import com.aiwork.helper.entity.GroupMember;
import com.aiwork.helper.repository.GroupMemberRepository;
import com.aiwork.helper.repository.GroupRepository;
import com.aiwork.helper.service.GroupService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class GroupServiceImpl implements GroupService {

    private final GroupMemberRepository groupMemberRepository;
    private final GroupRepository groupRepository;

    @Override
    public List<String> getGroupMemberIds(String groupId) {
        log.debug("获取群聊成员: groupId={}", groupId);

        List<GroupMember> members = groupMemberRepository.findByGroupId(groupId);

        return members.stream()
                .map(GroupMember::getUserId)
                .collect(Collectors.toList());
    }

    @Override
    public void addMember(String groupId, String userId) {
        log.info("添加群聊成员: groupId={}, userId={}", groupId, userId);

        // 检查是否已存在
        if (groupMemberRepository.existsByGroupIdAndUserId(groupId, userId)) {
            log.debug("用户已在群中: groupId={}, userId={}", groupId, userId);
            return;
        }

        long currentTime = System.currentTimeMillis() / 1000;

        GroupMember member = new GroupMember();
        member.setGroupId(groupId);
        member.setUserId(userId);
        member.setCreateAt(currentTime);
        member.setUpdateAt(currentTime);

        groupMemberRepository.save(member);
        log.info("成功添加群聊成员: groupId={}, userId={}", groupId, userId);
    }

    @Override
    public void removeMember(String groupId, String userId) {
        log.info("移除群聊成员: groupId={}, userId={}", groupId, userId);
        groupMemberRepository.deleteByGroupIdAndUserId(groupId, userId);
    }

    @Override
    public boolean isMember(String groupId, String userId) {
        return groupMemberRepository.existsByGroupIdAndUserId(groupId, userId);
    }

    @Override
    public Long getMemberCount(String groupId) {
        return groupMemberRepository.countByGroupId(groupId);
    }

    @Override
    public void addMembers(String groupId, List<String> userIds) {
        log.info("批量添加群聊成员: groupId={}, count={}", groupId, userIds.size());

        long currentTime = System.currentTimeMillis() / 1000;

        for (String userId : userIds) {
            // 检查是否已存在
            if (groupMemberRepository.existsByGroupIdAndUserId(groupId, userId)) {
                log.debug("用户已在群中，跳过: groupId={}, userId={}", groupId, userId);
                continue;
            }

            GroupMember member = new GroupMember();
            member.setGroupId(groupId);
            member.setUserId(userId);
            member.setCreateAt(currentTime);
            member.setUpdateAt(currentTime);

            groupMemberRepository.save(member);
        }

        log.info("批量添加群聊成员完成: groupId={}, count={}", groupId, userIds.size());
    }

    @Override
    public void saveGroupMeta(String groupId, String groupName, String creatorId) {
        long now = System.currentTimeMillis() / 1000;
        Group group = groupRepository.findByGroupId(groupId).orElseGet(Group::new);
        group.setGroupId(groupId);
        group.setGroupName(groupName);
        if (group.getCreatorId() == null) {
            group.setCreatorId(creatorId);
        }
        if (group.getCreateAt() == null) {
            group.setCreateAt(now);
        }
        group.setUpdateAt(now);
        groupRepository.save(group);
        log.info("保存群基本信息: groupId={}, groupName={}, creatorId={}", groupId, groupName, creatorId);
    }

    @Override
    public List<GroupResponse> listGroupsByUser(String userId) {
        log.debug("查询用户加入的群: userId={}", userId);
        List<GroupMember> memberships = groupMemberRepository.findByUserId(userId);
        if (memberships.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> groupIds = memberships.stream()
                .map(GroupMember::getGroupId)
                .distinct()
                .collect(Collectors.toList());
        List<Group> groups = groupRepository.findByGroupIdIn(groupIds);
        Map<String, Group> groupMap = groups.stream()
                .collect(Collectors.toMap(Group::getGroupId, g -> g));
        // 每个群的成员ID列表
        List<String> allGroupIds = groups.stream().map(Group::getGroupId).collect(Collectors.toList());
        Map<String, List<String>> membersByGroup = groupMemberRepository.findByGroupIdIn(allGroupIds).stream()
                .collect(Collectors.groupingBy(
                        GroupMember::getGroupId,
                        Collectors.mapping(GroupMember::getUserId, Collectors.toList())
                ));
        return groups.stream()
                .map(g -> GroupResponse.builder()
                        .groupId(g.getGroupId())
                        .groupName(g.getGroupName())
                        .creatorId(g.getCreatorId())
                        .createAt(g.getCreateAt())
                        .memberIds(membersByGroup.getOrDefault(g.getGroupId(), Collections.emptyList()))
                        .build())
                .collect(Collectors.toList());
    }
}

