package org.dromara.survey.support.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.support.service.IFileService;
import org.dromara.survey.support.service.dto.SurveyFileDto;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * C 端附件上传与下载
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/app/survey/file")
public class AppSurveyFileController extends BaseController {

    private final IFileService fileService;

    /**
     * 上传（multipart：questionId + file）
     */
    @PostMapping("/upload")
    public R<Map<String, Object>> upload(@RequestParam Long questionId, @RequestParam("file") MultipartFile file) {
        SurveyFileDto dto = fileService.upload(questionId, file, ServletUtils.getClientIP());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("fileId", dto.getId());
        result.put("fileName", dto.getFileName());
        result.put("size", dto.getFileSize());
        result.put("ext", dto.getExt());
        return R.ok(result);
    }

    /**
     * 下载
     */
    @GetMapping("/{fileId}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long fileId, @RequestParam(required = false) String sign) {
        IFileService.FileDownload download = fileService.download(fileId, sign);
        SurveyFileDto meta = download.meta();
        try {
            byte[] bytes = download.resource().getContentAsByteArray();
            String encoded = URLEncoder.encode(meta.getFileName(), StandardCharsets.UTF_8).replace("+", "%20");
            MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
            if (meta.getMimeType() != null) {
                try {
                    mediaType = MediaType.parseMediaType(meta.getMimeType());
                } catch (Exception ignored) {
                    // 回退二进制流
                }
            }
            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                .contentType(mediaType)
                .body(bytes);
        } catch (IOException e) {
            throw new ServiceException("附件读取失败");
        }
    }
}
