package com.rehab.controller;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.rehab.common.Result;
import com.rehab.config.RehabProperties;
import com.rehab.entity.Video;
import com.rehab.service.VideoService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/videos")
@RequiredArgsConstructor
public class VideoController {

    private final VideoService videoService;
    private final RehabProperties props;

    @PostMapping
    public Result<Video> upload(@RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String title) throws IOException {
        return Result.ok(videoService.upload(file, title));
    }

    @GetMapping
    public Result<List<Video>> list() {
        return Result.ok(videoService.list());
    }

    @GetMapping("/{id}")
    public Result<Video> get(@PathVariable Long id) {
        return Result.ok(videoService.get(id));
    }

    @GetMapping("/{id}/play")
    public Result<Map<String, Object>> play(@PathVariable Long id) {
        return Result.ok(videoService.playUrl(id));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        videoService.delete(id);
        return Result.ok();
    }

    /** 视频流播放：校验时效签名后按 Range 分段输出（支持拖动进度） */
    @GetMapping("/stream/{id}")
    public void stream(@PathVariable Long id,
            @RequestParam long expires,
            @RequestParam String sign,
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        if (!videoService.verifySign(id, expires, sign)) {
            writeJson(response, 403, "{\"code\":403,\"message\":\"视频链接无效或已过期\"}");
            return;
        }
        Video video = videoService.get(id);
        // video.url 形如 "uploads/video/xxx.mp4"，是相对工作目录的路径，直接解析即可
        Path path = Paths.get(video.getUrl()).toAbsolutePath().normalize();
        File file = path.toFile();
        if (!file.exists()) {
            response.setStatus(404);
            return;
        }
        long length = file.length();
        String contentType = video.getMimeType() == null ? "application/octet-stream" : video.getMimeType();
        response.setContentType(contentType);
        response.setHeader("Accept-Ranges", "bytes");

        String rangeHeader = request.getHeader("Range");
        if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
            String range = rangeHeader.substring(6);
            long start = 0;
            long end = length - 1;
            int dash = range.indexOf('-');
            try {
                if (dash == 0) {
                    long suffix = Long.parseLong(range.substring(1));
                    start = Math.max(length - suffix, 0);
                } else {
                    start = Long.parseLong(range.substring(0, dash));
                    if (dash < range.length() - 1) {
                        end = Math.min(Long.parseLong(range.substring(dash + 1)), length - 1);
                    }
                }
            } catch (NumberFormatException e) {
                start = 0;
            }
            if (start > end || start >= length) {
                response.setStatus(416);
                response.setHeader("Content-Range", "bytes */" + length);
                return;
            }
            long contentLength = end - start + 1;
            response.setStatus(206);
            response.setHeader("Content-Range", "bytes " + start + "-" + end + "/" + length);
            response.setHeader("Content-Length", String.valueOf(contentLength));
            try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
                raf.seek(start);
                byte[] buffer = new byte[8192];
                long remaining = contentLength;
                OutputStream out = response.getOutputStream();
                while (remaining > 0) {
                    int read = raf.read(buffer, 0, (int) Math.min(buffer.length, remaining));
                    if (read == -1) {
                        break;
                    }
                    out.write(buffer, 0, read);
                    remaining -= read;
                }
                out.flush();
            }
        } else {
            response.setHeader("Content-Length", String.valueOf(length));
            try (InputStream in = new FileInputStream(file)) {
                OutputStream out = response.getOutputStream();
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
                out.flush();
            }
        }
    }

    private void writeJson(HttpServletResponse response, int status, String json) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(json);
    }
}
