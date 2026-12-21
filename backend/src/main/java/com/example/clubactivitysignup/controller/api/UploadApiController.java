package com.example.clubactivitysignup.controller.api;

import com.example.clubactivitysignup.common.ApiResponse;
import com.example.clubactivitysignup.common.BizException;
import com.example.clubactivitysignup.common.FileStorageService;
import com.example.clubactivitysignup.dto.upload.AttachmentResponse;
import com.example.clubactivitysignup.dto.upload.UploadResponse;
import com.example.clubactivitysignup.entity.ActivityAttachment;
import com.example.clubactivitysignup.repository.ActivityAttachmentRepository;
import com.example.clubactivitysignup.repository.ActivityRepository;
import com.example.clubactivitysignup.security.UserPrincipal;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 活动图片上传：magic bytes 校验通过后才落盘，记录附件元数据。
 */
@RestController
public class UploadApiController {

    private final FileStorageService fileStorageService;
    private final ActivityRepository activityRepository;
    private final ActivityAttachmentRepository attachmentRepository;

    public UploadApiController(FileStorageService fileStorageService, ActivityRepository activityRepository,
                               ActivityAttachmentRepository attachmentRepository) {
        this.fileStorageService = fileStorageService;
        this.activityRepository = activityRepository;
        this.attachmentRepository = attachmentRepository;
    }

    /** 通用图片上传：不绑定活动，返回 /uploads/xxx；仅登录用户可用。 */
    @PostMapping(value = "/api/uploads/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UploadResponse> uploadImage(@RequestParam("file") MultipartFile file,
                                                   @AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) {
            throw new BizException(1002, "未登录或登录已过期，请重新登录");
        }
        String storedName = fileStorageService.store(file);
        return ApiResponse.ok("上传成功", new UploadResponse("/uploads/" + storedName, storedName, file.getSize()));
    }

    @PostMapping(value = "/api/activities/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UploadResponse> upload(@PathVariable Long id,
                                              @RequestParam("file") MultipartFile file,
                                              @AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) {
            throw new BizException(1002, "未登录或登录已过期，请重新登录");
        }
        activityRepository.findById(id)
                .orElseThrow(() -> new BizException(404, "活动不存在或已被删除"));

        String storedName = fileStorageService.store(file);
        ActivityAttachment attachment = new ActivityAttachment();
        attachment.setActivityId(id);
        attachment.setFileName(file.getOriginalFilename() == null ? "image" : file.getOriginalFilename());
        attachment.setStoredName(storedName);
        attachment.setFileSize(file.getSize());
        attachment.setContentType(file.getContentType() == null ? "application/octet-stream" : file.getContentType());
        attachment.setUploaderId(principal.id());
        attachmentRepository.save(attachment);

        return ApiResponse.ok("上传成功", new UploadResponse("/uploads/" + storedName, storedName, file.getSize()));
    }

    @GetMapping("/api/activities/{id}/attachments")
    public ApiResponse<List<AttachmentResponse>> list(@PathVariable Long id) {
        return ApiResponse.ok(attachmentRepository.findByActivityIdOrderByUploadedAtDesc(id).stream()
                .map(item -> new AttachmentResponse(
                        item.getId(),
                        item.getFileName(),
                        "/uploads/" + item.getStoredName(),
                        item.getFileSize(),
                        item.getContentType(),
                        item.getUploadedAt()))
                .toList());
    }

    /** 删除活动图片：仅社团管理员/超级管理员可用，同时删磁盘文件与附件记录。 */
    @DeleteMapping("/api/activities/{id}/attachments/{attachmentId}")
    public ApiResponse<Void> deleteAttachment(@PathVariable Long id,
                                              @PathVariable Long attachmentId,
                                              @AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) {
            throw new BizException(1002, "未登录或登录已过期，请重新登录");
        }
        if (!principal.role().canManageActivity()) {
            throw new BizException(1003, "无权删除活动图片");
        }
        ActivityAttachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new BizException(404, "图片不存在"));
        if (!attachment.getActivityId().equals(id)) {
            throw new BizException(400, "图片不属于该活动");
        }
        fileStorageService.delete(attachment.getStoredName());
        attachmentRepository.delete(attachment);
        return ApiResponse.ok("删除成功", (Void) null);
    }
}
