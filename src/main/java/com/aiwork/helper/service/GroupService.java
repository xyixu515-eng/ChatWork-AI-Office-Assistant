package com.aiwork.helper.service;

import com.aiwork.helper.dto.response.GroupResponse;

import java.util.List;

public interface GroupService {

    /**
     * 获取群聊的所有成员ID列表
     * @param groupId 群ID (conversationId)
     * @return 成员用户ID列表
     */
    List<String> getGroupMemberIds(String groupId);

    /**
     * 添加用户到群聊
     * @param groupId 群ID
     * @param userId 用户ID
     */
    void addMember(String groupId, String userId);

    /**
     * 从群聊中移除用户
     * @param groupId 群ID
     * @param userId 用户ID
     */
    void removeMember(String groupId, String userId);

    /**
     * 检查用户是否在群中
     * @param groupId 群ID
     * @param userId 用户ID
     * @return 是否在群中
     */
    boolean isMember(String groupId, String userId);

    /**
     * 获取群成员数量
     * @param groupId 群ID
     * @return 成员数量
     */
    Long getMemberCount(String groupId);

    /**
     * 批量添加用户到群聊
     * @param groupId 群ID
     * @param userIds 用户ID列表
     */
    void addMembers(String groupId, List<String> userIds);

    /**
     * 保存/更新群基本信息（群名、创建者等 meta）
     * @param groupId   群ID
     * @param groupName 群名称
     * @param creatorId 创建者用户ID
     */
    void saveGroupMeta(String groupId, String groupName, String creatorId);

    /**
     * 查询当前用户加入的所有群（含基本信息+成员ID列表）
     * @param userId 用户ID
     * @return 群信息列表
     */
    List<GroupResponse> listGroupsByUser(String userId);
}


