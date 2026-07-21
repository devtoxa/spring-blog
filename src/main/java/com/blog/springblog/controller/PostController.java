package com.blog.springblog.controller;

import com.blog.springblog.entity.Attachment;
import com.blog.springblog.entity.Post;
import com.blog.springblog.repository.AttachmentRepository;
import com.blog.springblog.service.PostService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Controller
public class PostController {

    private final PostService postService;
    private final AttachmentRepository attachmentRepository;

    public PostController(PostService postService, AttachmentRepository attachmentRepository) {
        this.postService = postService;
        this.attachmentRepository = attachmentRepository;
    }

    @GetMapping("/")
    public String index(@RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size,
                        @RequestParam(required = false) String keyword,
                        Model model) {
        if (keyword != null && !keyword.trim().isEmpty()) {
            model.addAttribute("posts", postService.searchPosts(keyword, page, size));
            model.addAttribute("keyword", keyword);
        } else {
            model.addAttribute("posts", postService.getPostList(page, size));
        }
        model.addAttribute("categories", postService.getCategories());
        return "index";
    }

    @GetMapping("/category/{category}")
    public String categoryList(@PathVariable String category,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "10") int size,
                               Model model) {
        model.addAttribute("posts", postService.getPostListByCategory(category, page, size));
        model.addAttribute("categories", postService.getCategories());
        model.addAttribute("currentCategory", category);
        return "index";
    }

    @GetMapping("/post/write")
    public String writeForm(Model model) {
        model.addAttribute("categories", postService.getCategories());
        return "post/write";
    }

    @PostMapping("/post/write")
    public String writePost(@RequestParam String title,
                            @RequestParam String content,
                            @RequestParam(required = false) String category,
                            @RequestParam(value = "files", required = false) List<MultipartFile> files,
                            @AuthenticationPrincipal UserDetails userDetails,
                            RedirectAttributes redirectAttributes) throws IOException {
        Long userId = postService.getUserIdByUsername(userDetails.getUsername());
        Post post = postService.savePost(userId, title, content, category, files);
        redirectAttributes.addFlashAttribute("message", "게시글이 작성되었습니다.");
        return "redirect:/post/" + post.getId();
    }

    @GetMapping("/post/{id}")
    public String viewPost(@PathVariable Long id, Model model) {
        Post post = postService.getPost(id);
        model.addAttribute("post", post);
        return "post/view";
    }

    @GetMapping("/post/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Post post = postService.getPost(id);
        model.addAttribute("post", post);
        model.addAttribute("categories", postService.getCategories());
        return "post/write";
    }

    @PostMapping("/post/{id}/edit")
    public String updatePost(@PathVariable Long id,
                             @RequestParam String title,
                             @RequestParam String content,
                             @RequestParam(required = false) String category,
                             @RequestParam(value = "files", required = false) List<MultipartFile> files,
                             RedirectAttributes redirectAttributes) throws IOException {
        postService.updatePost(id, title, content, category, files);
        redirectAttributes.addFlashAttribute("message", "게시글이 수정되었습니다.");
        return "redirect:/post/" + id;
    }

    @PostMapping("/post/{id}/delete")
    public String deletePost(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        postService.deletePost(id);
        redirectAttributes.addFlashAttribute("message", "게시글이 삭제되었습니다.");
        return "redirect:/";
    }

    /**
     * PDF 뷰어 - 인라인 렌더링
     */
    @GetMapping("/view/{attachmentId}")
    public ResponseEntity<Resource> viewPdf(@PathVariable Long attachmentId) {
        Attachment attachment = attachmentRepository.findById(attachmentId).orElse(null);
        if (attachment == null) {
            return ResponseEntity.notFound().build();
        }

        File file = new File(attachment.getFilePath());
        if (!file.exists()) {
            return ResponseEntity.notFound().build();
        }

        FileSystemResource resource = new FileSystemResource(file);
        String encodedFilename;
        try {
            encodedFilename = URLEncoder.encode(attachment.getOriginalName(), StandardCharsets.UTF_8)
                    .replace("+", "%20");
        } catch (Exception e) {
            encodedFilename = "document.pdf";
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.add("Content-Disposition",
                "inline; filename*=UTF-8''" + encodedFilename);

        return new ResponseEntity<>(resource, headers, HttpStatus.OK);
    }

    /**
     * 파일 다운로드
     */
    @GetMapping("/download/{attachmentId}")
    public ResponseEntity<Resource> downloadFile(@PathVariable Long attachmentId) {
        Attachment attachment = attachmentRepository.findById(attachmentId).orElse(null);
        if (attachment == null) {
            return ResponseEntity.notFound().build();
        }

        File file = new File(attachment.getFilePath());
        if (!file.exists()) {
            return ResponseEntity.notFound().build();
        }

        FileSystemResource resource = new FileSystemResource(file);
        String encodedFilename;
        try {
            encodedFilename = URLEncoder.encode(attachment.getOriginalName(), StandardCharsets.UTF_8)
                    .replace("+", "%20");
        } catch (Exception e) {
            encodedFilename = "download";
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.add("Content-Disposition",
                "attachment; filename*=UTF-8''" + encodedFilename);

        return new ResponseEntity<>(resource, headers, HttpStatus.OK);
    }

    @PostMapping("/attachment/{id}/delete")
    @ResponseBody
    public ResponseEntity<Void> deleteAttachment(@PathVariable Long id) {
        try {
            postService.deleteAttachment(id);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * TOAST UI Editor 이미지 업로드 (AJAX)
     */
    @PostMapping("/upload/image")
    @ResponseBody
    public ResponseEntity<String> uploadImage(@RequestParam("image") MultipartFile image) {
        try {
            String originalName = image.getOriginalFilename();
            String extension = "";
            if (originalName != null && originalName.contains(".")) {
                extension = originalName.substring(originalName.lastIndexOf("."));
            }
            String storedName = java.util.UUID.randomUUID().toString() + extension;
            String uploadPath = "C:/Users/louis/OneDrive/spring-blog/upload/";
            File dir = new File(uploadPath);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            image.transferTo(new File(uploadPath + storedName));
            return ResponseEntity.ok("/upload/" + storedName);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
