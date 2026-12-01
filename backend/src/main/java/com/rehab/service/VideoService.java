package com.rehab.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rehab.common.BusinessException;
import com.rehab.common.UserContext;
import com.rehab.config.RehabProperties;
import com.rehab.entity.Video;
import com.rehab.mapper.VideoMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class VideoService {

    private final VideoMapper videoMapper;
    private final RehabProperties props;

    public List<Video> list() {
        return videoMapper.selectList(new LambdaQueryWrapper<Video>().orderByDesc(Video::getId));
    }

    public Video get(Long id) {
        return require(id);
    }

    public Video upload(MultipartFile file, String title) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "上传文件不能为空");
        }
        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf('.'));
        }
        String filename = UUID.randomUUID().toString().replace("-", "") + ext;
        Path dir = Paths.get(props.getUpload().getBaseDir(), "video").toAbsolutePath().normalize();
        Files.createDirectories(dir);
        Path target = dir.resolve(filename);
        file.transferTo(target.toFile());

        Video video = new Video();
        video.setTitle(title == null || title.isBlank() ? original : title);
        video.setUrl("uploads/video/" + filename);
        video.setDuration(0);
        video.setSize(file.getSize());
        video.setMimeType(file.getContentType());
        video.setUploaderId(UserContext.getUserId());
        video.setAuthType("PRIVATE");
        video.setStatus(1);
        videoMapper.insert(video);
        return video;
    }

    public void delete(Long id) {
        Video video = require(id);
        try {
            // video.url 相对工作目录：uploads/video/xxx.mp4
            Path p = Paths.get(video.getUrl()).toAbsolutePath().normalize();
            Files.deleteIfExists(p);
        } catch (IOException ignored) {
        }
        videoMapper.deleteById(id);
    }

    /** 获取播放地址：PUBLIC 直接返回静态地址；PRIVATE 返回带时效签名地址 */
    public java.util.Map<String, Object> playUrl(Long id) {
        Video video = require(id);
        java.util.Map<String, Object> map = new java.util.HashMap<>();
        map.put("videoId", video.getId());
        map.put("title", video.getTitle());
        map.put("authType", video.getAuthType());
        if ("PUBLIC".equals(video.getAuthType())) {
            map.put("url", "/" + video.getUrl());
        } else {
            long expires = System.currentTimeMillis() / 1000 + props.getUpload().getSignExpireSeconds();
            String sign = sign(video.getId() + ":" + expires);
            map.put("url", "/api/videos/stream/" + video.getId() + "?expires=" + expires + "&sign=" + sign);
            map.put("expires", expires);
        }
        return map;
    }

    /** 校验签名与时效 */
    public boolean verifySign(Long id, long expires, String sign) {
        if (sign == null || sign.isBlank()) {
            return false;
        }
        if (System.currentTimeMillis() / 1000 > expires) {
            return false;
        }
        String expected = sign(id + ":" + expires);
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                sign.getBytes(StandardCharsets.UTF_8));
    }

    private String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(props.getUpload().getSignSecret().getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new BusinessException(500, "签名生成失败");
        }
    }

    public Video require(Long id) {
        Video video = videoMapper.selectById(id);
        if (video == null) {
            throw new BusinessException(404, "视频不存在");
        }
        return video;
    }
}
