package com.blog.springblog.service;

import com.blog.springblog.entity.Attachment;
import com.blog.springblog.entity.Post;
import com.blog.springblog.entity.User;
import com.blog.springblog.repository.AttachmentRepository;
import com.blog.springblog.repository.PostRepository;
import com.blog.springblog.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * 게시글 비즈니스 로직 서비스
 * - 게시글 CRUD, 파일 업로드, 조회수 관리
 */
@Service
@Transactional
public class PostService {

    private final PostRepository postRepository;
    private final AttachmentRepository attachmentRepository;
    private final UserRepository userRepository;
    private final String uploadPath = "C:/Users/louis/OneDrive/spring-blog/upload/";

    public PostService(PostRepository postRepository,
                       AttachmentRepository attachmentRepository,
                       UserRepository userRepository) {
        this.postRepository = postRepository;
        this.attachmentRepository = attachmentRepository;
        this.userRepository = userRepository;
    }

    /**
     * 게시글 목록 조회 (페이징)
     */
    @Transactional(readOnly = true)
    public Page<Post> getPostList(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return postRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    /**
     * 카테고리별 게시글 목록 조회
     */
    @Transactional(readOnly = true)
    public Page<Post> getPostListByCategory(String category, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return postRepository.findByCategoryOrderByCreatedAtDesc(category, pageable);
    }

    /**
     * 키워드 검색
     */
    @Transactional(readOnly = true)
    public Page<Post> searchPosts(String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return postRepository.searchByKeyword(keyword, pageable);
    }

    /**
     * 게시글 상세 조회 + 조회수 증가
     */
    @Transactional
    public Post getPost(Long id) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("게시글을 찾을 수 없습니다. id=" + id));
        post.increaseViewCount();
        return post;
    }

    /**
     * 게시글 저장 (파일 첨부 포함)
     */
    public Post savePost(Long userId, String title, String content,
                         String category, List<MultipartFile> files) throws IOException {
        // 임시: 기본 사용자 사용 (추후 로그인 기능 연동)
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));

        Post post = new Post(user, title, content, category);
        post = postRepository.save(post);

        // 파일 업로드 처리
        if (files != null && !files.isEmpty()) {
            for (MultipartFile file : files) {
                if (!file.isEmpty()) {
                    Attachment attachment = saveFile(post, file);
                    post.addAttachment(attachment);
                }
            }
        }

        return post;
    }

    /**
     * 게시글 수정
     */
    public Post updatePost(Long postId, String title, String content,
                           String category, List<MultipartFile> files) throws IOException {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new IllegalArgumentException("게시글을 찾을 수 없습니다. id=" + postId));

        post.setTitle(title);
        post.setContent(content);
        post.setCategory(category);

        // 새 파일 업로드 처리
        if (files != null && !files.isEmpty()) {
            for (MultipartFile file : files) {
                if (!file.isEmpty()) {
                    Attachment attachment = saveFile(post, file);
                    post.addAttachment(attachment);
                }
            }
        }

        return postRepository.save(post);
    }

    /**
     * 게시글 삭제
     */
    public void deletePost(Long postId) {
        postRepository.deleteById(postId);
    }

    /**
     * 첨부파일 삭제
     */
    public void deleteAttachment(Long attachmentId) {
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new IllegalArgumentException("첨부파일을 찾을 수 없습니다."));
        // 실제 파일 삭제
        File file = new File(attachment.getFilePath());
        if (file.exists()) {
            file.delete();
        }
        attachmentRepository.deleteById(attachmentId);
    }

    /**
     * 카테고리 목록 조회
     */
    @Transactional(readOnly = true)
    public List<String> getCategories() {
        return postRepository.findDistinctCategories();
    }

    /**
     * 사용자 이름으로 사용자 ID 조회
     */
    @Transactional(readOnly = true)
    public Long getUserIdByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."))
                .getId();
    }

    /**
     * 파일 저장 로직
     * - UUID로 고유 파일명 생성
     * - 원본 파일명은 DB에 별도 보관
     */
    private Attachment saveFile(Post post, MultipartFile multipartFile) throws IOException {
        String originalName = multipartFile.getOriginalFilename();
        String extension = "";
        if (originalName != null && originalName.contains(".")) {
            extension = originalName.substring(originalName.lastIndexOf("."));
        }
        String storedName = UUID.randomUUID().toString() + extension;
        String filePath = uploadPath + storedName;

        // 디렉토리 생성 확인
        File dir = new File(uploadPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // 파일 저장
        multipartFile.transferTo(new File(filePath));

        return new Attachment(
                post,
                originalName,
                storedName,
                filePath,
                multipartFile.getSize(),
                multipartFile.getContentType()
        );
    }
}
