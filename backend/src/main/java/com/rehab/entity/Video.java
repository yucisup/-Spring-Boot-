package com.rehab.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("video")
public class Video {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String url;
    private String coverUrl;
    private Integer duration;
    private Long size;
    private String mimeType;
    private Long uploaderId;
    private String authType;
    private Integer status;
    private LocalDateTime createdAt;
}
