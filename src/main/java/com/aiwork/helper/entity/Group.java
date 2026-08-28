package com.aiwork.helper.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Data
@Document(collection = "group")
public class Group {

    @Id
    private String id;

    /**
     * 群ID（与会话ID一致，作为业务主键）
     */
    @Indexed(unique = true)
    @Field("groupId")
    private String groupId;

    /**
     * 群名称
     */
    @Field("groupName")
    private String groupName;

    /**
     * 创建者用户ID
     */
    @Field("creatorId")
    private String creatorId;

    /**
     * 群公告/描述（可选，预留）
     */
    @Field("description")
    private String description;

    @Field("createAt")
    private Long createAt;

    @Field("updateAt")
    private Long updateAt;
}
